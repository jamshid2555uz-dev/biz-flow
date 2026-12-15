package com.example

import com.example.localization.AppLanguage
import com.example.localization.stringsFor
import com.example.util.BizFormatters
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class ExampleUnitTest {
    @Test
    fun allThreeLanguagesProvideDistinctTranslations() {
        val uz = stringsFor(AppLanguage.UZ)
        val ru = stringsFor(AppLanguage.RU)
        val en = stringsFor(AppLanguage.EN)

        assertEquals("Asosiy", uz.navHome)
        assertEquals("Главная", ru.navHome)
        assertEquals("Home", en.navHome)

        assertEquals("Google orqali kirish", uz.signInWithGoogle)
        assertEquals("Войти через Google", ru.signInWithGoogle)
        assertEquals("Sign in with Google", en.signInWithGoogle)
    }

    @Test
    fun currencyFormattingRespectsCurrencyCode() {
        val uzs = BizFormatters.formatMoney(150000.0, "UZS", AppLanguage.UZ)
        assertTrue(uzs.contains("150"))
        assertTrue(uzs.endsWith("so‘m"))

        val usd = BizFormatters.formatMoney(42.5, "USD", AppLanguage.EN)
        assertEquals("$42.50", usd)
    }

    @Test
    fun calendarDayAndMonthHelpersWorkCorrectly() {
        val cal1 = Calendar.getInstance().apply { set(2026, Calendar.DECEMBER, 15, 9, 0, 0) }
        val cal2 = Calendar.getInstance().apply { set(2026, Calendar.DECEMBER, 15, 21, 30, 0) }
        val cal3 = Calendar.getInstance().apply { set(2026, Calendar.DECEMBER, 16, 9, 0, 0) }

        assertTrue(BizFormatters.isSameDay(cal1.timeInMillis, cal2.timeInMillis))
        assertFalse(BizFormatters.isSameDay(cal1.timeInMillis, cal3.timeInMillis))
        assertTrue(BizFormatters.isSameMonth(cal1.timeInMillis, cal3.timeInMillis))
    }

    @Test
    fun ownershipAndAdminTranslationsAreComplete() {
        AppLanguage.entries.forEach { lang ->
            val s = stringsFor(lang)
            assertEquals("Jamshid Burxonov", s.ownershipCreatorName)
            assertTrue(s.ownershipExplanation.contains("Jamshid Burxonov"))
            assertTrue(s.adminPanelTitle.isNotBlank())
        }
    }
}
