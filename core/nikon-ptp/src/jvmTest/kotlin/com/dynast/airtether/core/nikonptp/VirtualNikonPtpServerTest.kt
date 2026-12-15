package com.dynast.airtether.core.nikonptp

import com.dynast.airtether.core.nikonptp.protocol.PtpConstants
import com.dynast.airtether.core.nikonptp.session.NikonSessionManager
import com.dynast.airtether.core.nikonptp.transport.TcpIpPtpTransport
import com.dynast.airtether.core.nikonptp.transport.VirtualNikonPtpServer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds

class VirtualNikonPtpServerTest {

    @Test
    fun streamsLiveViewAndCapturesObjectOverLoopbackTcpIpPtp() = runBlocking {
        withTimeout(15_000.milliseconds) {
            val server = VirtualNikonPtpServer(bindHost = "127.0.0.1", ioDispatcher = Dispatchers.IO)
            val clientScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
            val port = server.start(port = 0).getOrThrow()
            val transport = TcpIpPtpTransport(
                host = "127.0.0.1",
                port = port,
                ioDispatcher = Dispatchers.IO,
            )
            val session = NikonSessionManager(
                transport = transport,
                scope = clientScope,
            )

            try {
                val sampleJpeg = ByteArray(256) { idx ->
                    when (idx) {
                        0 -> 0xFF.toByte()
                        1 -> 0xD8.toByte()
                        254 -> 0xFF.toByte()
                        255 -> 0xD9.toByte()
                        else -> (idx and 0x7F).toByte()
                    }
                }
                server.updateLiveViewFrame(sampleJpeg, width = 960, height = 540)

                assertTrue(session.openSession(sessionId = 1u))
                assertTrue(session.startLiveView())

                val frame = session.fetchSingleLiveViewFrame().getOrThrow()
                assertEquals(960, frame.header.jpegDisplaySize.width)
                assertEquals(540, frame.header.jpegDisplaySize.height)
                assertContentEquals(sampleJpeg, frame.jpegBytes)

                // Trigger remote shutter and verify GetEvent -> GetObjectInfo -> GetObject
                val shutterRes = session.executeWithBusyRetry(PtpConstants.OP_NIKON_INITIATE_CAPTURE_REC_IN_SDRAM)
                assertTrue(shutterRes.isSuccess)

                val events = session.pollNikonEvents()
                val addedEvent = events.firstOrNull {
                    it.eventCode == PtpConstants.EVT_NIKON_OBJECT_ADDED_IN_SDRAM
                }
                assertTrue(addedEvent != null && addedEvent.parameter > 0u)

                val objectRes = session.executeWithBusyRetry(
                    opCode = PtpConstants.OP_GET_OBJECT,
                    params = listOf(addedEvent.parameter),
                )
                assertTrue(objectRes.isSuccess)
                assertContentEquals(sampleJpeg, objectRes.dataPayload)
            } finally {
                session.closeSession()
                clientScope.cancel()
                server.stop()
            }
        }
    }

    @Test
    fun asyncStillCaptureHookPublishesStillJpegWithoutBlockingLiveView() = runBlocking {
        withTimeout(15_000.milliseconds) {
            val previewJpeg = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0x01, 0x02, 0xFF.toByte(), 0xD9.toByte())
            val stillJpeg = byteArrayOf(
                0xFF.toByte(), 0xD8.toByte(),
                0xFF.toByte(), 0xE1.toByte(), 0x00, 0x04, 0x45, 0x78,
                0xFF.toByte(), 0xD9.toByte(),
            )
            var shutterTriggered = false
            lateinit var server: VirtualNikonPtpServer
            server = VirtualNikonPtpServer(
                bindHost = "127.0.0.1",
                ioDispatcher = Dispatchers.IO,
                onShutterRequested = {
                    shutterTriggered = true
                    true
                },
            )
            val clientScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
            val port = server.start(port = 0).getOrThrow()
            val transport = TcpIpPtpTransport(
                host = "127.0.0.1",
                port = port,
                ioDispatcher = Dispatchers.IO,
            )
            val session = NikonSessionManager(
                transport = transport,
                scope = clientScope,
            )

            try {
                server.updateLiveViewFrame(previewJpeg, width = 960, height = 540)
                assertTrue(session.openSession(sessionId = 2u))
                assertTrue(session.startLiveView())

                val shutterRes = session.executeWithBusyRetry(PtpConstants.OP_INITIATE_CAPTURE)
                assertTrue(shutterRes.isSuccess)
                assertTrue(shutterTriggered)

                // LiveView remains responsive before async still capture completes
                val liveFrame = session.fetchSingleLiveViewFrame().getOrThrow()
                assertContentEquals(previewJpeg, liveFrame.jpegBytes)
                assertTrue(session.pollNikonEvents().isEmpty())

                // Publish async still JPEG (as Camera2 ImageReader would)
                server.captureCurrentFrame(stillJpeg)

                val events = session.pollNikonEvents()
                val addedEvent = events.firstOrNull {
                    it.eventCode == PtpConstants.EVT_NIKON_OBJECT_ADDED_IN_SDRAM
                }
                assertTrue(addedEvent != null && addedEvent.parameter > 0u)

                val objectRes = session.executeWithBusyRetry(
                    opCode = PtpConstants.OP_GET_OBJECT,
                    params = listOf(addedEvent.parameter),
                )
                assertTrue(objectRes.isSuccess)
                assertContentEquals(stillJpeg, objectRes.dataPayload)
            } finally {
                session.closeSession()
                clientScope.cancel()
                server.stop()
            }
        }
    }
}
