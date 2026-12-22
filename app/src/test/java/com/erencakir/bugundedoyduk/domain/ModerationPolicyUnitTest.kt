package com.erencakir.bugundedoyduk.domain

import com.erencakir.bugundedoyduk.data.model.UserProfile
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
    fun verifiedAdminRejectsLocalOrSpoofedProfilesAndAcceptsOnlyRealCloudUid() {
        val localSpoof = UserProfile(
            uid = "local_spoof123",
            email = "ecakir04@gmail.com",
            displayName = "Spoof",
            username = "spoof",
            isEmailVerified = true,
            isCloudBacked = false
        )
        val wrongUidCloud = localSpoof.copy(uid = "wrongCloudUid999", isCloudBacked = true)
        val realAdmin = localSpoof.copy(uid = "matcyMaTLSSeCQZEQlPBy1JEyef2", isCloudBacked = true)

        assertFalse("Yerel/OTP profili admin yetkisi alamamalı", ModerationPolicy.isVerifiedAdmin(localSpoof))
        assertFalse("Farklı UID'li bulut profili admin yetkisi alamamalı", ModerationPolicy.isVerifiedAdmin(wrongUidCloud))
        assertFalse("Null profil admin olamamalı", ModerationPolicy.isVerifiedAdmin(null))
        assertTrue("Gerçek bulut UID + yönetici e-postası kabul edilmeli", ModerationPolicy.isVerifiedAdmin(realAdmin))
    }

    @Test
    fun ambientTracksContainSixSlowViolinInterleavedWithSixOtherSlowTracks() {
        val tracks = com.erencakir.bugundedoyduk.data.voice.AmbientTrack.entries
        assertEquals(12, tracks.size)
        val violinCount = tracks.count { it.name.endsWith("_VIOLIN") }
        assertEquals("6 özgün slow keman parçası olmalı", 6, violinCount)
        // Karışık sıralama: çift indeksler slow keman, tek indeksler diğer slow müzikler
        tracks.forEachIndexed { idx, track ->
            if (idx % 2 == 0) {
                assertTrue("Çift sıradaki parça slow keman olmalı: ${track.title}", track.name.endsWith("_VIOLIN"))
            } else {
                assertFalse("Tek sıradaki parça diğer slow müzik olmalı: ${track.title}", track.name.endsWith("_VIOLIN"))
            }
        }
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
}
