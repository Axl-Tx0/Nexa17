package com.example

import com.example.core.ApkReleaseUploader
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ApkReleaseUploaderTest {

    @Test
    fun `parseReleaseSummaryJson extracts tag version notes and versioned apk link`() {
        val rawJson = """
            {
              "tag_name": "v1.4",
              "name": "NEXA17 v1.4",
              "body": "Subida directa desde la aplicación y mejoras de rendimiento.",
              "assets": [
                {
                  "name": "NEXA17-v1.4.apk",
                  "browser_download_url": "https://github.com/Axl-Tx0/Nexa17/releases/download/v1.4/NEXA17-v1.4.apk"
                }
              ]
            }
        """.trimIndent()

        val summary = ApkReleaseUploader.parseReleaseSummaryJson(rawJson, "Axl-Tx0/Nexa17")
        assertEquals("1.4", summary.versionName)
        assertEquals("Subida directa desde la aplicación y mejoras de rendimiento.", summary.releaseNotes)
        assertEquals(
            "https://github.com/Axl-Tx0/Nexa17/releases/download/v1.4/NEXA17-v1.4.apk",
            summary.apkDownloadUrl
        )
        assertEquals("NEXA17-v1.4.apk", summary.assetName)
    }

    @Test
    fun `parseReleaseSummaryJson falls back to release latest url when assets empty`() {
        val rawJson = """
            {
              "tag_name": "V2.0.1",
              "body": "",
              "assets": []
            }
        """.trimIndent()

        val summary = ApkReleaseUploader.parseReleaseSummaryJson(rawJson, "Axl-Tx0/Nexa17")
        assertEquals("2.0.1", summary.versionName)
        assertEquals("", summary.releaseNotes)
        assertEquals("https://github.com/Axl-Tx0/Nexa17/releases/latest", summary.apkDownloadUrl)
    }

    @Test
    fun `extractVersionFromFileName parses semantic versions from apk filenames`() {
        assertEquals("1.4", ApkReleaseUploader.extractVersionFromFileName("NEXA17-v1.4.apk"))
        assertEquals("2.1.3", ApkReleaseUploader.extractVersionFromFileName("app-release-2.1.3.apk"))
        assertNull(ApkReleaseUploader.extractVersionFromFileName("NEXA17.apk"))
    }
}
