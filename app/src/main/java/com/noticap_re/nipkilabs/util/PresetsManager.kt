package com.noticap_re.nipkilabs.util

import com.noticap_re.nipkilabs.data.CommunityPresetsState
import com.noticap_re.nipkilabs.data.LimitWindow
import com.noticap_re.nipkilabs.data.SmartProtectionProfiles
import com.noticap_re.nipkilabs.data.UserPreset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID

/**
 * Handles serialization, import/export, and GitHub community fetching for user-made
 * and creator-shared notification presets.
 */
object PresetsManager {

    const val GITHUB_PRESETS_PAGE_URL = "https://github.com/tonyhoopsMAX/Noticap/tree/main/presets"
    const val GITHUB_REPO_URL = "https://github.com/tonyhoopsMAX/Noticap"
    private const val GITHUB_PRESETS_INDEX_URL =
        "https://raw.githubusercontent.com/tonyhoopsMAX/Noticap/main/presets/index.json"

    fun encodeList(presets: List<UserPreset>): String {
        val arr = JSONArray()
        presets.forEach { arr.put(toJson(it)) }
        return arr.toString()
    }

    fun decodeList(raw: String): List<UserPreset> {
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    parsePresetObject(arr.getJSONObject(i))?.let { add(it) }
                }
            }
        }.getOrDefault(emptyList())
    }

    fun exportPresetJson(preset: UserPreset): String {
        val root = JSONObject().apply {
            put("type", "noticap_preset")
            put("version", 1)
            put("preset", toJson(preset))
        }
        return root.toString(2)
    }

    /**
     * Parses a single preset JSON, a `{ "preset": ... }` wrapper, or `{ "presets": [...] }` array.
     */
    fun parseImportedPresets(rawJson: String): List<UserPreset> {
        val trimmed = rawJson.trim()
        if (trimmed.isEmpty()) return emptyList()
        return runCatching {
            when {
                trimmed.startsWith("[") -> {
                    val arr = JSONArray(trimmed)
                    buildList {
                        for (i in 0 until arr.length()) {
                            parsePresetObject(arr.getJSONObject(i), forceNewId = true)?.let { add(it) }
                        }
                    }
                }
                else -> {
                    val obj = JSONObject(trimmed)
                    when {
                        obj.has("presets") -> {
                            val arr = obj.getJSONArray("presets")
                            buildList {
                                for (i in 0 until arr.length()) {
                                    parsePresetObject(arr.getJSONObject(i), forceNewId = true)?.let { add(it) }
                                }
                            }
                        }
                        obj.has("preset") -> listOfNotNull(
                            parsePresetObject(obj.getJSONObject("preset"), forceNewId = true),
                        )
                        else -> listOfNotNull(parsePresetObject(obj, forceNewId = true))
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun toJson(p: UserPreset): JSONObject = JSONObject().apply {
        put("id", p.id)
        put("name", p.name.trim().take(48))
        put("description", p.description.trim().take(160))
        put("author", p.author.trim().take(36))
        put("isCommunity", p.isCommunity)
        put("messagingLimit", p.messagingLimit)
        put("emailLimit", p.emailLimit)
        put("socialLimit", p.socialLimit)
        put("videoLimit", p.videoLimit)
        put("shoppingLimit", p.shoppingLimit)
        put("gameLimitPerWeek", p.gameLimitPerWeek)
        put("globalDefaultLimit", p.globalDefaultLimit)
        put("globalDefaultWindow", p.globalDefaultWindow.name)
        put(
            "smartProfiles",
            JSONObject().apply {
                put("protectMediaPlayback", p.smartProfiles.protectMediaPlayback)
                put("protectLiveActivities", p.smartProfiles.protectLiveActivities)
                put("protectOngoingServices", p.smartProfiles.protectOngoingServices)
                put("protectCallsAlarms", p.smartProfiles.protectCallsAlarms)
                put("protectOtpBanking", p.smartProfiles.protectOtpBanking)
                put("autoCapNoisyCategories", p.smartProfiles.autoCapNoisyCategories)
            },
        )
    }

    private fun parsePresetObject(
        obj: JSONObject,
        forceNewId: Boolean = false,
        markCommunity: Boolean = false,
    ): UserPreset? {
        val name = obj.optString("name").trim().take(48)
        if (name.isEmpty()) return null
        val spObj = obj.optJSONObject("smartProfiles")
        val profiles = if (spObj != null) {
            SmartProtectionProfiles(
                protectMediaPlayback = spObj.optBoolean("protectMediaPlayback", true),
                protectLiveActivities = spObj.optBoolean("protectLiveActivities", true),
                protectOngoingServices = spObj.optBoolean("protectOngoingServices", true),
                protectCallsAlarms = spObj.optBoolean("protectCallsAlarms", true),
                protectOtpBanking = spObj.optBoolean("protectOtpBanking", true),
                autoCapNoisyCategories = spObj.optBoolean("autoCapNoisyCategories", true),
            )
        } else {
            SmartProtectionProfiles()
        }
        val window = LimitWindow.entries.firstOrNull {
            it.name.equals(obj.optString("globalDefaultWindow"), ignoreCase = true)
        } ?: LimitWindow.DAY

        val resolvedId = if (forceNewId || obj.optString("id").isBlank()) {
            "preset_${UUID.randomUUID().toString().take(8)}"
        } else {
            obj.optString("id")
        }

        return UserPreset(
            id = resolvedId,
            name = name,
            description = obj.optString("description").trim().take(160),
            author = obj.optString("author").ifBlank { if (markCommunity) "Community" else "Imported" }.take(36),
            isCommunity = markCommunity || obj.optBoolean("isCommunity", false),
            messagingLimit = obj.optInt("messagingLimit", 6).coerceIn(0, 50),
            emailLimit = obj.optInt("emailLimit", 6).coerceIn(0, 50),
            socialLimit = obj.optInt("socialLimit", 2).coerceIn(0, 50),
            videoLimit = obj.optInt("videoLimit", 2).coerceIn(0, 50),
            shoppingLimit = obj.optInt("shoppingLimit", 1).coerceIn(0, 50),
            gameLimitPerWeek = obj.optInt("gameLimitPerWeek", 1).coerceIn(0, 50),
            globalDefaultLimit = obj.optInt("globalDefaultLimit", 3).coerceIn(0, 50),
            globalDefaultWindow = window,
            smartProfiles = profiles,
        )
    }

    suspend fun fetchCommunityPresetsFromGitHub(): CommunityPresetsState = withContext(Dispatchers.IO) {
        var conn: HttpURLConnection? = null
        try {
            val url = URL(GITHUB_PRESETS_INDEX_URL)
            conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8_000
                readTimeout = 8_000
                setRequestProperty("Accept", "application/json")
                setRequestProperty("User-Agent", "NotiCapOG")
            }
            val code = conn.responseCode
            if (code == HttpURLConnection.HTTP_NOT_FOUND) {
                return@withContext CommunityPresetsState.Empty(
                    "No community presets published on GitHub yet. Visit the repository to browse updates or share your own!",
                )
            }
            if (code !in 200..299) {
                return@withContext CommunityPresetsState.Error("GitHub returned HTTP $code. Try again later.")
            }
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            val presets = parseImportedPresets(body).map { it.copy(isCommunity = true) }
            if (presets.isEmpty()) {
                CommunityPresetsState.Empty("No presets listed yet in the GitHub repo.")
            } else {
                CommunityPresetsState.Loaded(presets)
            }
        } catch (e: Exception) {
            CommunityPresetsState.Error(
                "Couldn't reach GitHub (${e.localizedMessage ?: "offline"}). You can still create or import presets locally.",
            )
        } finally {
            conn?.disconnect()
        }
    }
}
