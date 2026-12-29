package com.example

import com.example.data.preferences.AppSettings
import com.example.data.preferences.SupportedLanguages
import com.example.ui.screens.HistoryTimeFilter
import org.junit.Assert.*
import org.junit.Test
import java.util.Calendar

class ExampleUnitTest {
    @Test
    fun addition_isCorrect() {
        assertEquals(4, 2 + 2)
    }

    @Test
    fun supportedLanguages_systemDefaultExists() {
        val defaultLang = SupportedLanguages.getByCode("SYSTEM")
        assertEquals("SYSTEM", defaultLang.code)
        assertEquals("System Default", defaultLang.name)
    }

    @Test
    fun supportedLanguages_fallbackWorksForUnknown() {
        val fallback = SupportedLanguages.getByCode("unknown_code")
        assertEquals("SYSTEM", fallback.code)
    }

    @Test
    fun supportedLanguages_containsCommonLanguages() {
        val swahili = SupportedLanguages.getByCode("sw")
        assertEquals("Swahili", swahili.name)
        assertEquals("Kiswahili", swahili.nativeName)

        val spanish = SupportedLanguages.getByCode("es")
        assertEquals("Spanish", spanish.name)

        val french = SupportedLanguages.getByCode("fr")
        assertEquals("French", french.name)
    }

    @Test
    fun appSettings_defaultLanguageIsSystem() {
        val settings = AppSettings()
        assertEquals("SYSTEM", settings.languageCode)
    }

    @Test
    fun historyTimeFilter_labelsExist() {
        val strings = com.example.ui.i18n.AppStrings()
        assertEquals("All Time", HistoryTimeFilter.ALL.getLabel(strings))
        assertEquals("Today", HistoryTimeFilter.TODAY.getLabel(strings))
        assertEquals("Yesterday", HistoryTimeFilter.YESTERDAY.getLabel(strings))
        assertEquals("This Week", HistoryTimeFilter.THIS_WEEK.getLabel(strings))
        assertEquals("This Month", HistoryTimeFilter.THIS_MONTH.getLabel(strings))
        assertEquals("Older", HistoryTimeFilter.OLDER.getLabel(strings))
    }
}

