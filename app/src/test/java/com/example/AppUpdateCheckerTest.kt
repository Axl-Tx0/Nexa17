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
}
