package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.core.AppUpdateChecker
import com.example.core.AppUpdateState
import com.example.core.SecureTokenCipher
import com.example.domain.model.AppSettings
import com.example.domain.model.AspectRatioFormat
import com.example.domain.model.CustomSubtitlePreset
import com.example.domain.model.ExportQuality
import com.example.domain.model.SyncPreference
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.IOException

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

        val CACHED_REQ_MANDATORY = booleanPreferencesKey("cached_req_update_mandatory")
        val CACHED_REQ_VERSION_CODE = intPreferencesKey("cached_req_update_code")
        val CACHED_REQ_VERSION_NAME = stringPreferencesKey("cached_req_update_name")
        val CACHED_REQ_NOTES = stringPreferencesKey("cached_req_update_notes")
        val CACHED_REQ_URL = stringPreferencesKey("cached_req_update_url")
        val ADMIN_GITHUB_TOKEN = stringPreferencesKey("admin_github_pat_local")
        val COMPLETED_GUIDE_ACCOUNT_KEYS = stringPreferencesKey("completed_guide_account_keys")
        val CUSTOM_PRESETS_JSON = stringPreferencesKey("custom_subtitle_presets_json")
    }

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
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

    val settingsFlow: Flow<AppSettings> = context.nexaSettingsDataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs ->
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

    fun cachedMandatoryUpdateFlow(
        currentVersionName: String,
        currentVersionCode: Int
    ): Flow<AppUpdateState.UpdateAvailable?> = context.nexaSettingsDataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs ->
            val isMandatory = prefs[Keys.CACHED_REQ_MANDATORY] ?: false
            if (!isMandatory) return@map null
            val targetCode = prefs[Keys.CACHED_REQ_VERSION_CODE] ?: 0
            val targetName = prefs[Keys.CACHED_REQ_VERSION_NAME].orEmpty()
            val stillOutdated = AppUpdateChecker.isUpdateRequired(
                currentVersionName = currentVersionName,
                currentVersionCode = currentVersionCode,
                remoteVersionName = targetName,
                remoteVersionCode = targetCode
            )
            if (!stillOutdated) return@map null
            AppUpdateState.UpdateAvailable(
                currentVersion = currentVersionName,
                latestVersion = targetName.ifBlank { currentVersionName },
                latestVersionCode = if (targetCode > 0) targetCode else currentVersionCode + 1,
                releaseNotes = prefs[Keys.CACHED_REQ_NOTES].orEmpty()
                    .ifBlank { "Actualización obligatoria requerida para usar NEXA17." },
                releaseUrl = prefs[Keys.CACHED_REQ_URL].orEmpty(),
                isMandatory = true
            )
        }

    suspend fun saveMandatoryUpdateCache(update: AppUpdateState.UpdateAvailable) {
        if (!update.isMandatory) {
            clearMandatoryUpdateCache()
            return
        }
        context.nexaSettingsDataStore.edit { prefs ->
            prefs[Keys.CACHED_REQ_MANDATORY] = true
            prefs[Keys.CACHED_REQ_VERSION_CODE] = update.latestVersionCode
            prefs[Keys.CACHED_REQ_VERSION_NAME] = update.latestVersion
            prefs[Keys.CACHED_REQ_NOTES] = update.releaseNotes
            prefs[Keys.CACHED_REQ_URL] = update.releaseUrl
        }
    }

    suspend fun clearMandatoryUpdateCache() {
        context.nexaSettingsDataStore.edit { prefs ->
            prefs.remove(Keys.CACHED_REQ_MANDATORY)
            prefs.remove(Keys.CACHED_REQ_VERSION_CODE)
            prefs.remove(Keys.CACHED_REQ_VERSION_NAME)
            prefs.remove(Keys.CACHED_REQ_NOTES)
            prefs.remove(Keys.CACHED_REQ_URL)
        }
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

    val adminGithubTokenFlow: Flow<String> = context.nexaSettingsDataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs ->
            SecureTokenCipher.decrypt(prefs[Keys.ADMIN_GITHUB_TOKEN].orEmpty())
        }

    suspend fun saveAdminGithubToken(token: String) {
        context.nexaSettingsDataStore.edit { prefs ->
            val trimmed = token.trim()
            if (trimmed.isBlank()) {
                prefs.remove(Keys.ADMIN_GITHUB_TOKEN)
            } else {
                prefs[Keys.ADMIN_GITHUB_TOKEN] = SecureTokenCipher.encrypt(trimmed)
            }
        }
    }

    suspend fun migratePlaintextAdminTokenIfNeeded() {
        context.nexaSettingsDataStore.edit { prefs ->
            val raw = prefs[Keys.ADMIN_GITHUB_TOKEN].orEmpty().trim()
            if (raw.isNotEmpty() && !SecureTokenCipher.isEncrypted(raw)) {
                prefs[Keys.ADMIN_GITHUB_TOKEN] = SecureTokenCipher.encrypt(raw)
            }
        }
    }

    val customPresetsFlow: Flow<List<CustomSubtitlePreset>> = context.nexaSettingsDataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs -> decodeCustomPresets(prefs[Keys.CUSTOM_PRESETS_JSON]) }

    private fun decodeCustomPresets(raw: String?): List<CustomSubtitlePreset> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            json.decodeFromString<List<CustomSubtitlePreset>>(raw)
        }.getOrDefault(emptyList())
    }

    suspend fun saveCustomPreset(preset: CustomSubtitlePreset) {
        context.nexaSettingsDataStore.edit { prefs ->
            val existing = decodeCustomPresets(prefs[Keys.CUSTOM_PRESETS_JSON])
                .filterNot { it.id == preset.id || it.name.equals(preset.name, ignoreCase = true) }
            val updated = (listOf(preset) + existing).take(30)
            prefs[Keys.CUSTOM_PRESETS_JSON] = json.encodeToString(updated)
        }
    }

    suspend fun deleteCustomPreset(presetId: String) {
        context.nexaSettingsDataStore.edit { prefs ->
            val updated = decodeCustomPresets(prefs[Keys.CUSTOM_PRESETS_JSON])
                .filterNot { it.id == presetId }
            prefs[Keys.CUSTOM_PRESETS_JSON] = json.encodeToString(updated)
        }
    }

    val completedGuideAccountKeysFlow: Flow<Set<String>> = context.nexaSettingsDataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs -> decodeIdList(prefs[Keys.COMPLETED_GUIDE_ACCOUNT_KEYS]).toSet() }

    suspend fun markGuideCompletedForAccount(accountKeys: Collection<String>) {
        val cleanNewKeys = accountKeys.map { it.trim() }.filter { it.isNotBlank() }
        if (cleanNewKeys.isEmpty()) return
        context.nexaSettingsDataStore.edit { prefs ->
            val existing = decodeIdList(prefs[Keys.COMPLETED_GUIDE_ACCOUNT_KEYS])
            prefs[Keys.COMPLETED_GUIDE_ACCOUNT_KEYS] = encodeIdList(existing + cleanNewKeys)
        }
    }
}
