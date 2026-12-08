package com.dynast.airtether.ingest

/**
 * Platform-aware controller for starting and stopping the FTP server.
 * On Android, delegates to a ForegroundService so FTP Port 2121 survives backgrounding.
 */
interface FtpHostController {
    suspend fun start(port: Int = 2121)
    suspend fun stop()
}

expect fun createPlatformFtpHostController(ftpService: FtpIngestService): FtpHostController
