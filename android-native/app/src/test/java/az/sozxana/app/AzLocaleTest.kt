package az.sozxana.app

import az.sozxana.app.domain.locale.AzLocale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AzLocaleTest {
    @Test
    fun alphabetAndKeyboardContainAll32LettersWithoutW() {
        assertEquals(32, AzLocale.ALPHABET_UPPER.size)
        assertEquals(32, AzLocale.ALPHABET_LOWER.size)
        assertFalse(AzLocale.ALPHABET_UPPER.contains("W"))
        val flat = AzLocale.KEYBOARD_ROWS.flatten()
        assertEquals(32, flat.size)
        assertEquals(32, flat.toSet().size)
        assertFalse(flat.contains("W"))
        for (letter in AzLocale.ALPHABET_UPPER) {
            assertTrue(flat.contains(letter))
        }
    }

    @Test
    fun handlesDottedAndDotlessICorrectly() {
        assertEquals("İ", AzLocale.toAzUpper("i"))
        assertEquals("I", AzLocale.toAzUpper("ı"))
        assertEquals("i", AzLocale.toAzLower("İ"))
        assertEquals("ı", AzLocale.toAzLower("I"))
        assertEquals("BAKI", AzLocale.toAzUpper("bakı"))
        assertEquals("ŞƏKİ", AzLocale.toAzUpper("şəki"))
        assertEquals("şəki", AzLocale.toAzLower("ŞƏKİ"))
    }

    @Test
    fun neverFoldsAzerbaijaniCharacters() {
        assertEquals("Ə", AzLocale.toAzUpper("ə"))
        assertEquals("Ş", AzLocale.toAzUpper("ş"))
        assertEquals("Ç", AzLocale.toAzUpper("ç"))
        assertEquals("Ğ", AzLocale.toAzUpper("ğ"))
        assertEquals("Ü", AzLocale.toAzUpper("ü"))
        assertEquals("Ö", AzLocale.toAzUpper("ö"))
        assertEquals("GƏNCƏŞƏKİ", AzLocale.normalizeAnswer("Gəncə-Şəki"))
        assertFalse(AzLocale.isAzLetter("W"))
        assertTrue(AzLocale.isValidAzWord("BAZARDÜZÜ"))
    }
}
