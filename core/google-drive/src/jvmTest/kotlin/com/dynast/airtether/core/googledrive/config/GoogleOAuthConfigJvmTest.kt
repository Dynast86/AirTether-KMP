package com.dynast.airtether.core.googledrive.config

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

class GoogleOAuthConfigJvmTest {

    @Test
    fun parsesGoogleInstalledClientSecretJson() {
        val sampleJson = """
            {
              "installed": {
                "client_id": "123456-abc.apps.googleusercontent.com",
                "project_id": "airtether-demo",
                "auth_uri": "https://accounts.google.com/o/oauth2/auth",
                "token_uri": "https://oauth2.googleapis.com/token",
                "client_secret": "GOCSPX-test-secret",
                "redirect_uris": ["http://localhost"]
              }
            }
        """.trimIndent()

        val creds = parseGoogleClientSecretJson(sampleJson)
        assertNotNull(creds)
        assertEquals("123456-abc.apps.googleusercontent.com", creds.clientId)
        assertEquals("GOCSPX-test-secret", creds.clientSecret)
    }
}
