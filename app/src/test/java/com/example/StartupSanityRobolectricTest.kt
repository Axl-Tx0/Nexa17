package com.example

import android.content.Context
import android.graphics.BitmapFactory
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.core.AppUpdateState
import com.example.data.local.NexaDatabase
import com.example.data.local.SettingsDataStore
import com.example.ui.components.MandatoryUpdateBlockingOverlay
import com.example.ui.theme.Nexa17Theme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class StartupSanityRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `startup drawables decode cleanly within safe memory bounds`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val drawables = listOf(
            R.drawable.nexa17_logo to 512,
            R.drawable.img_home_header_bg_1796329815418 to 1200,
            R.drawable.img_home_promo_banner_1796329816879 to 1200
        )

        drawables.forEach { (resId, maxDim) ->
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeResource(context.resources, resId, opts)
            assertTrue("Drawable $resId width ${opts.outWidth} <= $maxDim", opts.outWidth in 1..maxDim)
            assertTrue("Drawable $resId height ${opts.outHeight} <= $maxDim", opts.outHeight in 1..maxDim)

            val bitmap = BitmapFactory.decodeResource(context.resources, resId)
            assertNotNull("Decoded bitmap for $resId should not be null", bitmap)
            assertTrue(
                "Bitmap byteCount (${bitmap.byteCount}) must stay far below 100MB limit",
                bitmap.byteCount < 8 * 1024 * 1024
            )
            bitmap.recycle()
        }
    }

    @Test
    fun `room database opens with destructive fallbacks cleanly`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, NexaDatabase::class.java)
            .addMigrations(NexaDatabase.MIGRATION_1_2)
            .fallbackToDestructiveMigration(dropAllTables = true)
            .fallbackToDestructiveMigrationOnDowngrade(dropAllTables = true)
            .allowMainThreadQueries()
            .build()

        assertNotNull(db.projectDao())
        db.close()
    }

    @Test
    fun `main activity launches without uncaught startup crash`() {
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        val activity = controller.get()
        assertNotNull(activity)
        controller.pause().stop().destroy()
    }

    @Test
    fun `mandatory update overlay locks standard user and hides admin toggle`() {
        var recheckCount = 0
        val mandatoryUpdate = AppUpdateState.UpdateAvailable(
            currentVersion = "1.0",
            latestVersion = "1.2",
            latestVersionCode = 2,
            releaseNotes = "Correcciones críticas de sincronización.",
            releaseUrl = "https://github.com/example/nexa17/releases/latest",
            isMandatory = true
        )

        composeTestRule.setContent {
            Nexa17Theme {
                MandatoryUpdateBlockingOverlay(
                    update = mandatoryUpdate,
                    isAdmin = false,
                    githubRepoSlug = "example/nexa17",
                    statusMessage = null,
                    onRecheckUpdates = { recheckCount++ },
                    onAdminPublishUpdate = { _, _, _, _, _, _ -> }
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("mandatory_update_overlay").assertIsDisplayed()
        composeTestRule.onNodeWithTag("mandatory_update_download_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("mandatory_update_recheck_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("mandatory_update_admin_override_toggle").assertDoesNotExist()

        composeTestRule.onNodeWithTag("mandatory_update_recheck_button").performClick()
        assertEquals(1, recheckCount)
    }

    @Test
    fun `mandatory update cache locks outdated version and unlocks when updated`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val store = SettingsDataStore(context)
        store.saveMandatoryUpdateCache(
            AppUpdateState.UpdateAvailable(
                currentVersion = "1.0",
                latestVersion = "1.2",
                latestVersionCode = 2,
                releaseNotes = "Actualización obligatoria",
                releaseUrl = "https://example.com/release",
                isMandatory = true
            )
        )

        val locked = store.cachedMandatoryUpdateFlow("1.0", 1).first()
        assertNotNull(locked)
        assertEquals(true, locked?.isMandatory)
        assertEquals("1.2", locked?.latestVersion)

        val unlocked = store.cachedMandatoryUpdateFlow("1.2", 2).first()
        assertNull(unlocked)

        store.clearMandatoryUpdateCache()
    }
}
