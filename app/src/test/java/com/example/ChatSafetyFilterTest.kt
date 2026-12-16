package com.example

import com.example.social.ChatFilterResult
import com.example.social.ChatSafetyFilter
import com.example.social.QrCodeHelper
import com.example.social.SafeCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ChatSafetyFilterTest {

    @Test
    fun safeFriendlyMessagesPass() {
        val res = ChatSafetyFilter.evaluateFreeText("Merhaba dostum, zümrüt adada buluşalım!")
        assertTrue(res is ChatFilterResult.Allowed)
    }

    @Test
    fun linksAndUrlsAreBlocked() {
        assertTrue(ChatSafetyFilter.evaluateFreeText("https://example.com tıkla") is ChatFilterResult.Blocked)
        assertTrue(ChatSafetyFilter.evaluateFreeText("www.oyun.com gel") is ChatFilterResult.Blocked)
        assertTrue(ChatSafetyFilter.evaluateFreeText("test.org") is ChatFilterResult.Blocked)
    }

    @Test
    fun phoneNumbersAndEmailsAreBlocked() {
        assertTrue(ChatSafetyFilter.evaluateFreeText("beni ara 0532 123 45 67") is ChatFilterResult.Blocked)
        assertTrue(ChatSafetyFilter.evaluateFreeText("numaram 5551234") is ChatFilterResult.Blocked)
        assertTrue(ChatSafetyFilter.evaluateFreeText("mailim ali@ornek.com") is ChatFilterResult.Blocked)
    }

    @Test
    fun profanityAndLeetspeakAreBlocked() {
        assertTrue(ChatSafetyFilter.evaluateFreeText("çok aptal bir oyun") is ChatFilterResult.Blocked)
        assertTrue(ChatSafetyFilter.evaluateFreeText("s4l4k mısın") is ChatFilterResult.Blocked)
    }

    @Test
    fun qrAndAnimalCodeParsingWork() {
        val codeId = "QR_ABCD1234EF"
        val encoded = QrCodeHelper.encodePayload(codeId)
        assertEquals(codeId, QrCodeHelper.parseScannedPayload(encoded))
        assertNull(QrCodeHelper.parseScannedPayload("https://malicious.site"))

        val animals = SafeCatalog.parseAnimalCodeId("AN_kedi_tilki_panda")
        assertEquals(3, animals.size)
        assertEquals("kedi", animals[0].id)
    }
}
