package com.example

import com.example.ui.components.NexaGuideTarget
import com.example.ui.components.NexaOnboardingSteps
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NewUserOnboardingTest {

    @Test
    fun `shouldShowGuide waits until DataStore keys are loaded`() {
        assertFalse(
            NexaOnboardingSteps.shouldShowGuide(
                isAdmin = false,
                isInitializing = false,
                uid = "user_123",
                email = "nuevo@gmail.com",
                completedKeys = null
            )
        )
    }

    @Test
    fun `shouldShowGuide shows for brand new non-admin email and hides after completion`() {
        val uid = "user_new_1"
        val email = "PersonaNueva@Gmail.com"
        assertTrue(
            NexaOnboardingSteps.shouldShowGuide(
                isAdmin = false,
                isInitializing = false,
                uid = uid,
                email = email,
                completedKeys = emptySet()
            )
        )

        val savedKeys = NexaOnboardingSteps.buildGuideAccountKeys(uid, email)
        assertFalse(
            NexaOnboardingSteps.shouldShowGuide(
                isAdmin = false,
                isInitializing = false,
                uid = uid,
                email = email.lowercase(),
                completedKeys = savedKeys
            )
        )

        // Different new email on the same phone still receives the guide
        assertTrue(
            NexaOnboardingSteps.shouldShowGuide(
                isAdmin = false,
                isInitializing = false,
                uid = "user_new_2",
                email = "otracuenta@gmail.com",
                completedKeys = savedKeys
            )
        )
    }

    @Test
    fun `shouldShowGuide never auto-triggers for verified admin account`() {
        assertFalse(
            NexaOnboardingSteps.shouldShowGuide(
                isAdmin = true,
                isInitializing = false,
                uid = "admin_1",
                email = "axeldelvalle737@gmail.com",
                completedKeys = emptySet()
            )
        )
    }

    @Test
    fun `defaultSteps starts with project creation explanation and covers core sections`() {
        val steps = NexaOnboardingSteps.defaultSteps
        assertEquals(6, steps.size)
        assertEquals(NexaGuideTarget.CREATE_PROJECT, steps.first().target)
        assertTrue(steps.first().description.contains("crear un nuevo proyecto", ignoreCase = true))
        assertTrue(steps.all { it.title.isNotBlank() && it.description.isNotBlank() })
    }
}
