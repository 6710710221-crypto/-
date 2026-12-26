package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.R
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "road_inspect_prefs")

data class AppSettings(
    val appsScriptUrl: String = "",
    val spreadsheetUrl: String = "",
    val autoSyncSheets: Boolean = true,
    val appQrUrl: String = "",
    val defaultInspectorName: String = "",
    val lastSyncedAtMillis: Long = 0L
)

class AppPreferences(private val context: Context) {
    private val defaultAppQrUrl = context.getString(R.string.default_app_qr_url)

    private object Keys {
        val APPS_SCRIPT_URL = stringPreferencesKey("apps_script_url")
        val SPREADSHEET_URL = stringPreferencesKey("spreadsheet_url")
        val AUTO_SYNC_SHEETS = booleanPreferencesKey("auto_sync_sheets")
        val APP_QR_URL = stringPreferencesKey("app_qr_url")
        val INSPECTOR_NAME = stringPreferencesKey("inspector_name")
        val LAST_SYNCED_AT = longPreferencesKey("last_synced_at")
    }

    val settingsFlow: Flow<AppSettings> = context.dataStore.data.map { prefs ->
        AppSettings(
            appsScriptUrl = prefs[Keys.APPS_SCRIPT_URL].orEmpty(),
            spreadsheetUrl = prefs[Keys.SPREADSHEET_URL].orEmpty(),
            autoSyncSheets = prefs[Keys.AUTO_SYNC_SHEETS] ?: true,
            appQrUrl = prefs[Keys.APP_QR_URL]?.takeIf { it.isNotBlank() } ?: defaultAppQrUrl,
            defaultInspectorName = prefs[Keys.INSPECTOR_NAME].orEmpty(),
            lastSyncedAtMillis = prefs[Keys.LAST_SYNCED_AT] ?: 0L
        )
    }

    suspend fun saveSheetsConfig(
        appsScriptUrl: String,
        spreadsheetUrl: String,
        autoSync: Boolean,
        inspectorName: String
    ) {
        context.dataStore.edit { prefs ->
            prefs[Keys.APPS_SCRIPT_URL] = appsScriptUrl.trim()
            prefs[Keys.SPREADSHEET_URL] = spreadsheetUrl.trim()
            prefs[Keys.AUTO_SYNC_SHEETS] = autoSync
            prefs[Keys.INSPECTOR_NAME] = inspectorName.trim()
        }
    }

    suspend fun saveAppQrUrl(url: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.APP_QR_URL] = url.trim().ifBlank { defaultAppQrUrl }
        }
    }

    suspend fun updateLastSyncedAt(timestampMillis: Long) {
        context.dataStore.edit { prefs ->
            prefs[Keys.LAST_SYNCED_AT] = timestampMillis
        }
    }
}
