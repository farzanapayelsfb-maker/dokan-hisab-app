package com.example

import com.example.util.BengaliFormat
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BengaliFormatTest {

    @Test
    fun `formatTaka uses bangladeshi grouping and bengali digits`() {
        assertEquals("৳ ০", BengaliFormat.formatTaka(0L))
        assertEquals("৳ ৫০০", BengaliFormat.formatTaka(500_00L))
        assertEquals("৳ ১,৫০০", BengaliFormat.formatTaka(1_500_00L))
        assertEquals("৳ ১,২৫,০০০", BengaliFormat.formatTaka(125_000_00L))
        assertEquals("৳ ১২,৩৪,৫৬৭.৫০", BengaliFormat.formatTaka(1_234_567_50L))
        assertEquals("৳ ৫০.০৫", BengaliFormat.formatTaka(50_05L))
    }

    @Test
    fun `parseTakaToPaisa handles bengali and english digits cleanly`() {
        assertEquals(500_00L, BengaliFormat.parseTakaToPaisa("500"))
        assertEquals(500_00L, BengaliFormat.parseTakaToPaisa("৫০০"))
        assertEquals(1250_50L, BengaliFormat.parseTakaToPaisa("৳ ১,২৫০.৫০"))
        assertEquals(120_50L, BengaliFormat.parseTakaToPaisa("120.5"))
        assertEquals(0L, BengaliFormat.parseTakaToPaisa("০"))
        assertEquals(-1L, BengaliFormat.parseTakaToPaisa("-50"))
        assertNull(BengaliFormat.parseTakaToPaisa(""))
        assertNull(BengaliFormat.parseTakaToPaisa("abc"))
        assertNull(BengaliFormat.parseTakaToPaisa("12.345"))
    }

    @Test
    fun `phone validation and normalization supports bengali digits`() {
        assertEquals("01711223344", BengaliFormat.normalizePhoneDigits("০১৭১১-২২৩৩৪৪"))
        assertTrue(BengaliFormat.isValidPhone("০১৭১১২২৩৩৪৪"))
        assertTrue(BengaliFormat.isValidPhone("+8801711223344"))
        assertFalse(BengaliFormat.isValidPhone("12345"))
        assertEquals("০১৭১১২২৩৩৪৪", BengaliFormat.displayPhone("01711223344"))
    }

    @Test
    fun `firstLetterAvatar handles bengali names safely`() {
        assertEquals("ক", BengaliFormat.firstLetterAvatar("করিম মিয়া"))
        assertEquals("র", BengaliFormat.firstLetterAvatar("  রহিম"))
        assertEquals("ক", BengaliFormat.firstLetterAvatar(""))
    }
}
