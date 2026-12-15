package com.example.localization

import androidx.compose.runtime.staticCompositionLocalOf
import java.util.Locale

enum class AppLanguage(val code: String, val displayName: String, val shortLabel: String) {
    UZ("uz", "O‘zbekcha", "O‘z"),
    RU("ru", "Русский", "Рус"),
    EN("en", "English", "Eng");

    fun toLocale(): Locale = when (this) {
        UZ -> Locale.Builder().setLanguage("uz").setRegion("UZ").build()
        RU -> Locale.Builder().setLanguage("ru").setRegion("RU").build()
        EN -> Locale.US
    }

    companion object {
        fun fromCode(code: String?): AppLanguage =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: UZ
    }
}

val LocalStrings = staticCompositionLocalOf<BizStrings> { StringsUz }

fun stringsFor(language: AppLanguage): BizStrings = when (language) {
    AppLanguage.UZ -> StringsUz
    AppLanguage.RU -> StringsRu
    AppLanguage.EN -> StringsEn
}
