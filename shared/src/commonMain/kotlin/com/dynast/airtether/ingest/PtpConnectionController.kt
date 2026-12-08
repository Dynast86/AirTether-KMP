package com.dynast.airtether.ingest

import com.dynast.airtether.core.nikonptp.protocol.PtpConstants
import com.dynast.airtether.core.nikonptp.session.NikonSessionManager
import com.dynast.airtether.core.nikonptp.transport.MockPtpTransport
import com.dynast.airtether.core.nikonptp.transport.PtpTransport
import com.dynast.airtether.core.nikonptp.transport.TcpIpPtpTransport

/**
 * Coordinates USB and Wi-Fi (PTP/IP) transport lifecycle on top of [NikonSessionManager].
 */
class PtpConnectionController(
    private val sessionManager: NikonSessionManager,
) {
    suspend fun attachUsbPtpTransport(
        transport: PtpTransport,
        autoStartLiveView: Boolean = false,
    ): Boolean {
        return sessionManager.swapTransport(
            newTransport = transport,
            autoStartLiveView = autoStartLiveView,
        )
    }

    suspend fun detachUsbPtpTransport() {
        sessionManager.closeSession()
        sessionManager.swapTransport(
            newTransport = MockPtpTransport(),
            autoStartLiveView = false,
        )
        sessionManager.closeSession()
    }

    suspend fun connectWifiPtp(
        host: String,
        port: Int = PtpConstants.PTP_IP_DEFAULT_PORT,
        autoStartLiveView: Boolean = true,
    ): Result<Unit> = runCatching {
        val trimmedHost = host.trim()
        require(trimmedHost.isNotEmpty()) { "Camera/Phone IP address cannot be empty" }
        val transport = TcpIpPtpTransport(
            host = trimmedHost,
            port = port,
        )
        val connected = sessionManager.swapTransport(
            newTransport = transport,
            autoStartLiveView = autoStartLiveView,
        )
        if (!connected) {
            error("Failed to connect to PTP/IP at $trimmedHost:$port")
        }
    }
}
