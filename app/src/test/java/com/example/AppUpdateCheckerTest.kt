package com.example

import com.example.core.AppUpdateChecker
import com.example.core.AppUpdateState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppUpdateCheckerTest {

    @Test
    fun `semantic version comparison detects newer remote versions`() {
        assertTrue(AppUpdateChecker.isRemoteVersionNewer("1.0", "1.1"))
        assertTrue(AppUpdateChecker.isRemoteVersionNewer("1.0", "v1.0.1"))
        assertTrue(AppUpdateChecker.isRemoteVersionNewer("v1.2.3", "1.3.0"))
        assertFalse(AppUpdateChecker.isRemoteVersionNewer("1.2", "1.2"))
        assertFalse(AppUpdateChecker.isRemoteVersionNewer("1.2", "v1.1.9"))
    }

    @Test
    fun `update available state defaults to mandatory`() {
        val state = AppUpdateState.UpdateAvailable(
            currentVersion = "1.0",
            latestVersion = "1.1",
            latestVersionCode = 2,
            releaseNotes = "Actualización crítica",
            releaseUrl = "https://github.com/axl/nexa17/releases/latest"
        )
        assertTrue(state.isMandatory)
    }

    @Test
    fun `sanitizeHttpsUrl rejects non-https schemes`() {
        assertEquals(
            "https://github.com/axl/nexa17/releases",
            AppUpdateChecker.sanitizeHttpsUrl(" https://github.com/axl/nexa17/releases ")
        )
        assertEquals("", AppUpdateChecker.sanitizeHttpsUrl("http://insecure.example.com/app.apk"))
        assertEquals("", AppUpdateChecker.sanitizeHttpsUrl("javascript:alert(1)"))
    }

    @Test
    fun `normalizeRepoSlug parses full urls and owner repo strings`() {
        assertEquals("axl/nexa17", AppUpdateChecker.normalizeRepoSlug("https://github.com/axl/nexa17.git"))
        assertEquals("axl/nexa17", AppUpdateChecker.normalizeRepoSlug("axl/nexa17"))
        assertEquals(null, AppUpdateChecker.normalizeRepoSlug("invalid-slug"))
    }

    @Test
    fun `normalizeDirectDownloadUrl converts Drive Dropbox and GitHub blob links to direct download`() {
        assertEquals(
            "https://drive.google.com/uc?export=download&id=1AbCdEfGhI",
            AppUpdateChecker.normalizeDirectDownloadUrl("https://drive.google.com/file/d/1AbCdEfGhI/view?usp=sharing")
        )
        assertEquals(
            "https://www.dropbox.com/s/abc123/nexa17.apk?dl=1",
            AppUpdateChecker.normalizeDirectDownloadUrl("https://www.dropbox.com/s/abc123/nexa17.apk?dl=0")
        )
        assertEquals(
            "https://raw.githubusercontent.com/axl/nexa17/main/releases/app.apk",
            AppUpdateChecker.normalizeDirectDownloadUrl("https://github.com/axl/nexa17/blob/main/releases/app.apk")
        )
    }

    @Test
    fun `extractDirectAssetUrlFromReleaseJson prefers apk browser_download_url`() {
        val rawJson = """
            {
              "tag_name": "v1.1",
              "assets": [
                {
                  "name": "checksums.txt",
                  "browser_download_url": "https://github.com/axl/nexa17/releases/download/v1.1/checksums.txt"
                },
                {
                  "name": "NEXA17-v1.1.apk",
                  "browser_download_url": "https://github.com/axl/nexa17/releases/download/v1.1/NEXA17-v1.1.apk"
                }
              ]
            }
        """.trimIndent()

        assertEquals(
            "https://github.com/axl/nexa17/releases/download/v1.1/NEXA17-v1.1.apk",
            AppUpdateChecker.extractDirectAssetUrlFromReleaseJson(rawJson)
        )
    }
}
