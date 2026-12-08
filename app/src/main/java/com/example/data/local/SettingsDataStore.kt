package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.model.AppSettings
import com.example.domain.model.AspectRatioFormat
import com.example.domain.model.ExportQuality
import com.example.domain.model.SyncPreference
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.nexaSettingsDataStore by preferencesDataStore(name = "nexa17_settings")

class SettingsDataStore(private val context: Context) {

    private object Keys {
        val SYNC_PREF = stringPreferencesKey("sync_preference")
        val DEFAULT_QUALITY = stringPreferencesKey("default_quality")
        val DEFAULT_ASPECT = stringPreferencesKey("default_aspect")
        val AUTO_SAVE = booleanPreferencesKey("auto_save")
        val CUSTOM_SERVER_URL = stringPreferencesKey("custom_server_url")
        val FAVORITE_STYLE_IDS = stringPreferencesKey("favorite_style_ids")
        val RECENT_STYLE_IDS = stringPreferencesKey("recent_style_ids")
        val GITHUB_REPO_SLUG = stringPreferencesKey("github_repo_slug")
    }

    private fun decodeIdList(raw: String?): List<String> =
        raw.orEmpty()
            .split("|")
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinct()

    private fun encodeIdList(ids: List<String>): String =
        ids.map { it.trim() }
            .filter { it.isNotBlank() }
            .distinct()
            .joinToString("|")

    val settingsFlow: Flow<AppSettings> = context.nexaSettingsDataStore.data.map { prefs ->
        AppSettings(
            syncPreference = prefs[Keys.SYNC_PREF]
                ?.let { runCatching { SyncPreference.valueOf(it) }.getOrNull() }
                ?: SyncPreference.AUTO,
            defaultQuality = prefs[Keys.DEFAULT_QUALITY]
                ?.let { runCatching { ExportQuality.valueOf(it) }.getOrNull() }
                ?: ExportQuality.FULL_HD_1080P,
            defaultAspectRatio = prefs[Keys.DEFAULT_ASPECT]
                ?.let { runCatching { AspectRatioFormat.valueOf(it) }.getOrNull() }
                ?: AspectRatioFormat.VERTICAL_9_16,
            autoSaveEnabled = prefs[Keys.AUTO_SAVE] ?: true,
            customAlignmentServerUrl = prefs[Keys.CUSTOM_SERVER_URL].orEmpty(),
            favoriteStyleIds = decodeIdList(prefs[Keys.FAVORITE_STYLE_IDS]),
            recentStyleIds = decodeIdList(prefs[Keys.RECENT_STYLE_IDS]),
            githubRepoSlug = prefs[Keys.GITHUB_REPO_SLUG].orEmpty()
        )
    }

    suspend fun updateSettings(transform: (AppSettings) -> AppSettings) {
        context.nexaSettingsDataStore.edit { prefs ->
            val current = AppSettings(
                syncPreference = prefs[Keys.SYNC_PREF]
                    ?.let { runCatching { SyncPreference.valueOf(it) }.getOrNull() }
                    ?: SyncPreference.AUTO,
                defaultQuality = prefs[Keys.DEFAULT_QUALITY]
                    ?.let { runCatching { ExportQuality.valueOf(it) }.getOrNull() }
                    ?: ExportQuality.FULL_HD_1080P,
                defaultAspectRatio = prefs[Keys.DEFAULT_ASPECT]
                    ?.let { runCatching { AspectRatioFormat.valueOf(it) }.getOrNull() }
                    ?: AspectRatioFormat.VERTICAL_9_16,
                autoSaveEnabled = prefs[Keys.AUTO_SAVE] ?: true,
                customAlignmentServerUrl = prefs[Keys.CUSTOM_SERVER_URL].orEmpty(),
                favoriteStyleIds = decodeIdList(prefs[Keys.FAVORITE_STYLE_IDS]),
                recentStyleIds = decodeIdList(prefs[Keys.RECENT_STYLE_IDS]),
                githubRepoSlug = prefs[Keys.GITHUB_REPO_SLUG].orEmpty()
            )
            val updated = transform(current)
            prefs[Keys.SYNC_PREF] = updated.syncPreference.name
            prefs[Keys.DEFAULT_QUALITY] = updated.defaultQuality.name
            prefs[Keys.DEFAULT_ASPECT] = updated.defaultAspectRatio.name
            prefs[Keys.AUTO_SAVE] = updated.autoSaveEnabled
            prefs[Keys.CUSTOM_SERVER_URL] = updated.customAlignmentServerUrl.trim()
            prefs[Keys.FAVORITE_STYLE_IDS] = encodeIdList(updated.favoriteStyleIds)
            prefs[Keys.RECENT_STYLE_IDS] = encodeIdList(updated.recentStyleIds.take(20))
            prefs[Keys.GITHUB_REPO_SLUG] = updated.githubRepoSlug.trim()
        }
    }
}
