package com.erencakir.bugundedoyduk.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TurkishVoiceRankerUnitTest {

    private val googleAndroidTurkishVoices = listOf(
        TtsVoiceCandidate("tr-tr-x-cfs-local", "tr-TR", 400, isNetworkRequired = false),
        TtsVoiceCandidate("tr-tr-x-efu-local", "tr-TR", 400, isNetworkRequired = false),
        TtsVoiceCandidate("tr-tr-x-efu-network", "tr-TR", 400, isNetworkRequired = true),
        TtsVoiceCandidate("tr-tr-x-mfm-local", "tr-TR", 400, isNetworkRequired = false),
        TtsVoiceCandidate("tr-tr-x-ama-local", "tr-TR", 400, isNetworkRequired = false),
        TtsVoiceCandidate("tr-tr-x-tmc-local", "tr-TR", 400, isNetworkRequired = false),
        TtsVoiceCandidate("tr-tr-x-tmc-network", "tr-TR", 400, isNetworkRequired = true),
        TtsVoiceCandidate("en-us-x-tpd-local", "en-US", 500, isNetworkRequired = false)
    )

    @Test
    fun selectsHighQualityTurkishMaleNetworkVoiceWhenOnline() {
        val result = TurkishVoiceRanker.selectBestMaleVoice(
            candidates = googleAndroidTurkishVoices,
            isOnline = true
        )
        assertEquals("tr-tr-x-tmc-network", result.voiceName)
        assertTrue(result.isConfirmedMale)
        assertEquals(1.00f, result.recommendedPitch, 0.001f)
    }

    @Test
    fun selectsLocalTurkishMaleVoiceWhenOffline() {
        val result = TurkishVoiceRanker.selectBestMaleVoice(
            candidates = googleAndroidTurkishVoices,
            isOnline = false
        )
        assertEquals("tr-tr-x-tmc-local", result.voiceName)
        assertTrue(result.isConfirmedMale)
    }

    @Test
    fun selectsAmaMaleVoiceOverFemaleVoicesWhenTmcUnavailable() {
        val withoutTmc = googleAndroidTurkishVoices.filterNot { it.name.contains("tmc") }
        val result = TurkishVoiceRanker.selectBestMaleVoice(
            candidates = withoutTmc,
            isOnline = false
        )
        assertEquals("tr-tr-x-ama-local", result.voiceName)
        assertTrue(result.isConfirmedMale)
    }

    @Test
    fun appliesWarmPitchFallbackWhenOnlyFemaleVoiceInstalled() {
        val femaleOnly = listOf(
            TtsVoiceCandidate("tr-tr-x-efu-local", "tr-TR", 400, isNetworkRequired = false)
        )
        val result = TurkishVoiceRanker.selectBestMaleVoice(
            candidates = femaleOnly,
            isOnline = true
        )
        assertEquals("tr-tr-x-efu-local", result.voiceName)
        assertFalse(result.isConfirmedMale)
        assertEquals(0.96f, result.recommendedPitch, 0.001f)
    }
}
