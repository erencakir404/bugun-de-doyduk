package com.erencakir.bugundedoyduk.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ModerationPolicyUnitTest {

    @Test
    fun adminEmailRecognizedCaseInsensitivelyAndOthersRejected() {
        assertTrue(ModerationPolicy.isAdminEmail("ecakir04@gmail.com"))
        assertTrue(ModerationPolicy.isAdminEmail("  ECAKIR04@GMAIL.COM "))
        assertFalse(ModerationPolicy.isAdminEmail("someone@gmail.com"))
        assertFalse(ModerationPolicy.isAdminEmail(null))
    }

    @Test
    fun autoBanTriggersAtThreeWarnings() {
        assertFalse(ModerationPolicy.shouldAutoBan(1))
        assertFalse(ModerationPolicy.shouldAutoBan(2))
        assertTrue(ModerationPolicy.shouldAutoBan(3))
        assertTrue(ModerationPolicy.shouldAutoBan(4))
    }

    @Test
    fun emailNormalizationAndMessagesAreConsistent() {
        assertEquals("test@example.com", ModerationPolicy.normalizeEmailKey("  TEST@Example.COM "))
        val banMsg = ModerationPolicy.formatBanMessage("Hakaret")
        assertTrue(banMsg.contains("Hakaret"))
        assertFalse(banMsg.contains("@gmail.com"))
        assertTrue(banMsg.contains("Google Play"))
        val warnMsg = ModerationPolicy.formatWarningBanner(2, "Spam")
        assertTrue(warnMsg.contains("2/3"))
        assertTrue(warnMsg.contains("Spam"))
    }

    @Test
    fun adminSessionRequiresVerifiedCloudAccount() {
        assertTrue(ModerationPolicy.isAdminSession("ecakir04@gmail.com", isCloudBacked = true, isEmailVerified = true))
        assertFalse(ModerationPolicy.isAdminSession("ecakir04@gmail.com", isCloudBacked = false, isEmailVerified = true))
        assertFalse(ModerationPolicy.isAdminSession("ecakir04@gmail.com", isCloudBacked = true, isEmailVerified = false))
        assertFalse(ModerationPolicy.isAdminSession("someone@gmail.com", isCloudBacked = true, isEmailVerified = true))
    }
}
