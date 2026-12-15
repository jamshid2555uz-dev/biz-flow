package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.localization.AppLanguage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.bizFlowDataStore by preferencesDataStore(name = "bizflow_prefs")

class LanguagePreferences(private val context: Context) {

    private val languageKey = stringPreferencesKey("preferred_language")

    val languageFlow: Flow<AppLanguage> = context.bizFlowDataStore.data
        .map { prefs -> AppLanguage.fromCode(prefs[languageKey]) }

    suspend fun setLanguage(language: AppLanguage) {
        context.bizFlowDataStore.edit { prefs ->
            prefs[languageKey] = language.code
        }
    }
}
