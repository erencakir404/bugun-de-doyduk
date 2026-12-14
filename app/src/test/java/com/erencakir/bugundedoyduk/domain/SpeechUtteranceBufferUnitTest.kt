package com.erencakir.bugundedoyduk.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SpeechUtteranceBufferUnitTest {

    @Test
    fun `wait window is exactly 5 seconds`() {
        assertEquals(5_000L, SpeechUtteranceBuffer.POST_SPEECH_WAIT_MS)
    }

    @Test
    fun `merges multiple paused speech segments into one complete query`() {
        val buf = SpeechUtteranceBuffer()
        assertTrue(buf.isEmpty())

        buf.append(listOf("Ben Bursa'da yaşıyorum"))
        assertEquals("Ben Bursa'da yaşıyorum", buf.previewText())

        buf.append(listOf("menemen için süt domates yumurta biber alacağım", "menemen için süt domates yumurta biber"))
        assertEquals("Ben Bursa'da yaşıyorum menemen için süt domates yumurta biber alacağım", buf.previewText())

        val flushed = buf.flushCandidates()
        assertTrue(buf.isEmpty())
        assertEquals(2, flushed.size)
        assertEquals("Ben Bursa'da yaşıyorum menemen için süt domates yumurta biber alacağım", flushed[0])
        assertEquals("Ben Bursa'da yaşıyorum menemen için süt domates yumurta biber", flushed[1])
    }

    @Test
    fun `identifies instant stop commands without delaying them`() {
        assertTrue(SpeechUtteranceBuffer.isInstantStopCommand("durdur"))
        assertTrue(SpeechUtteranceBuffer.isInstantStopCommand("Dinlemeyi kapat"))
        assertTrue(SpeechUtteranceBuffer.isInstantStopCommand("sus"))
        assertFalse(SpeechUtteranceBuffer.isInstantStopCommand("Bursa'da süt kaç lira"))
    }
}
