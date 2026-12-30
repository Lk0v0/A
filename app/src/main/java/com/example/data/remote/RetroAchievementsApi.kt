package com.example.data.remote

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class RaUserProfile(
    val username: String,
    val avatarUrl: String,
    val motto: String,
    val totalPoints: Int,
    val totalSoftcorePoints: Int,
    val totalTruePoints: Int,
    val memberSince: String,
    val status: String,
    val richPresence: String
)

data class RaRecentGame(
    val gameId: Int,
    val consoleId: Int,
    val consoleName: String,
    val title: String,
    val iconUrl: String,
    val numAchieved: Int,
    val numAchievedHardcore: Int,
    val numPossible: Int,
    val scoreAchieved: Int,
    val possibleScore: Int,
    val lastPlayed: String
)

data class RaAchievement(
    val id: Int,
    val title: String,
    val description: String,
    val points: Int,
    val trueRatio: Int,
    val badgeUrl: String,
    val lockedBadgeUrl: String,
    val dateEarned: String?,
    val dateEarnedHardcore: String?,
    val isMissable: Boolean
) {
    val isUnlocked: Boolean get() = !dateEarned.isNullOrBlank() || !dateEarnedHardcore.isNullOrBlank()
    val isHardcore: Boolean get() = !dateEarnedHardcore.isNullOrBlank()
}

data class RaGameProgress(
    val gameId: Int,
    val title: String,
    val consoleName: String,
    val iconUrl: String,
    val boxArtUrl: String,
    val numAchievements: Int,
    val numAwarded: Int,
    val numAwardedHardcore: Int,
    val completion: String,
    val achievements: List<RaAchievement>
)

data class RaGameSearchResult(
    val gameId: Int,
    val title: String,
    val consoleName: String,
    val iconUrl: String,
    val numAchievements: Int,
    val points: Int
)

class RetroAchievementsRepository(
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .build()
) {
    private val baseApi = "https://retroachievements.org/API"
    private val mediaBase = "https://media.retroachievements.org"

    suspend fun fetchUserProfile(username: String, apiKey: String): Result<RaUserProfile> =
        withContext(Dispatchers.IO) {
            runCatching {
                val url = "$baseApi/API_GetUserProfile.php".toHttpUrl().newBuilder()
                    .addQueryParameter("z", username.trim())
                    .addQueryParameter("y", apiKey.trim())
                    .addQueryParameter("u", username.trim())
                    .build()

                val json = JSONObject(getBody(url.toString()))
                val userPic = json.optString("UserPic")
                RaUserProfile(
                    username = json.optString("User").ifBlank { username.trim() },
                    avatarUrl = normalizeMediaUrl(userPic),
                    motto = json.optString("Motto"),
                    totalPoints = json.optInt("TotalPoints", 0),
                    totalSoftcorePoints = json.optInt("TotalSoftcorePoints", 0),
                    totalTruePoints = json.optInt("TotalTruePoints", 0),
                    memberSince = json.optString("MemberSince").take(10),
                    status = json.optString("Status"),
                    richPresence = json.optString("RichPresenceMsg")
                )
            }
        }

    suspend fun fetchRecentlyPlayed(username: String, apiKey: String): Result<List<RaRecentGame>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val url = "$baseApi/API_GetUserRecentlyPlayedGames.php".toHttpUrl().newBuilder()
                    .addQueryParameter("z", username.trim())
                    .addQueryParameter("y", apiKey.trim())
                    .addQueryParameter("u", username.trim())
                    .addQueryParameter("c", "12")
                    .build()

                val arr = JSONArray(getBody(url.toString()))
                buildList {
                    for (i in 0 until arr.length()) {
                        val obj = arr.optJSONObject(i) ?: continue
                        add(
                            RaRecentGame(
                                gameId = obj.optInt("GameID"),
                                consoleId = obj.optInt("ConsoleID"),
                                consoleName = obj.optString("ConsoleName"),
                                title = obj.optString("Title"),
                                iconUrl = normalizeMediaUrl(obj.optString("ImageIcon")),
                                numAchieved = obj.optInt("NumAchieved"),
                                numAchievedHardcore = obj.optInt("NumAchievedHardcore"),
                                numPossible = obj.optInt("NumPossibleAchievements"),
                                scoreAchieved = obj.optInt("ScoreAchieved"),
                                possibleScore = obj.optInt("PossibleScore"),
                                lastPlayed = obj.optString("LastPlayed").take(10)
                            )
                        )
                    }
                }
            }
        }

    suspend fun fetchGameProgress(
        username: String,
        apiKey: String,
        gameId: Int
    ): Result<RaGameProgress> = withContext(Dispatchers.IO) {
        runCatching {
            val url = "$baseApi/API_GetGameInfoAndUserProgress.php".toHttpUrl().newBuilder()
                .addQueryParameter("z", username.trim())
                .addQueryParameter("y", apiKey.trim())
                .addQueryParameter("u", username.trim())
                .addQueryParameter("g", gameId.toString())
                .build()

            val json = JSONObject(getBody(url.toString()))
            val achMap = json.optJSONObject("Achievements")
            val achievements = mutableListOf<RaAchievement>()
            if (achMap != null) {
                val keys = achMap.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    val obj = achMap.optJSONObject(key) ?: continue
                    val badge = obj.optString("BadgeName")
                    val type = obj.optString("type").ifBlank { obj.optString("Type") }
                    achievements.add(
                        RaAchievement(
                            id = obj.optInt("ID"),
                            title = obj.optString("Title"),
                            description = obj.optString("Description"),
                            points = obj.optInt("Points"),
                            trueRatio = obj.optInt("TrueRatio"),
                            badgeUrl = if (badge.isNotBlank()) "$mediaBase/Badge/$badge.png" else "",
                            lockedBadgeUrl = if (badge.isNotBlank()) "$mediaBase/Badge/${badge}_lock.png" else "",
                            dateEarned = obj.optString("DateEarned").takeIf { it.isNotBlank() && it != "null" },
                            dateEarnedHardcore = obj.optString("DateEarnedHardcore").takeIf { it.isNotBlank() && it != "null" },
                            isMissable = type.equals("missable", ignoreCase = true)
                        )
                    )
                }
            }

            // Sort unlocked first, then by points descending
            val sorted = achievements.sortedWith(
                compareByDescending<RaAchievement> { it.isHardcore }
                    .thenByDescending { it.isUnlocked }
                    .thenByDescending { it.points }
            )

            RaGameProgress(
                gameId = json.optInt("ID", gameId),
                title = json.optString("Title"),
                consoleName = json.optString("ConsoleName"),
                iconUrl = normalizeMediaUrl(json.optString("ImageIcon")),
                boxArtUrl = normalizeMediaUrl(json.optString("ImageBoxArt")),
                numAchievements = json.optInt("NumAchievements", sorted.size),
                numAwarded = json.optInt("NumAwardedToUser", 0),
                numAwardedHardcore = json.optInt("NumAwardedToUserHardcore", 0),
                completion = json.optString("UserCompletion").ifBlank { "0%" },
                achievements = sorted
            )
        }
    }

    suspend fun searchGamesByConsole(
        username: String,
        apiKey: String,
        consoleId: Int,
        query: String
    ): Result<List<RaGameSearchResult>> = withContext(Dispatchers.IO) {
        runCatching {
            val url = "$baseApi/API_GetGameList.php".toHttpUrl().newBuilder()
                .addQueryParameter("z", username.trim())
                .addQueryParameter("y", apiKey.trim())
                .addQueryParameter("i", consoleId.toString())
                .addQueryParameter("f", "1")
                .build()

            val arr = JSONArray(getBody(url.toString()))
            val q = query.trim().lowercase()
            val results = mutableListOf<RaGameSearchResult>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val title = obj.optString("Title")
                if (q.isNotBlank() && !title.lowercase().contains(q)) continue
                results.add(
                    RaGameSearchResult(
                        gameId = obj.optInt("ID"),
                        title = title,
                        consoleName = obj.optString("ConsoleName"),
                        iconUrl = normalizeMediaUrl(obj.optString("ImageIcon")),
                        numAchievements = obj.optInt("NumAchievements"),
                        points = obj.optInt("Points")
                    )
                )
                if (results.size >= 30) break
            }
            results
        }
    }

    private fun getBody(url: String): String {
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", "ArkDeck-Android/1.0")
            .header("Accept", "application/json")
            .build()

        httpClient.newCall(request).execute().use { response ->
            if (response.code == 401 || response.code == 403) {
                error("Credenciais inválidas do RetroAchievements (verifique usuário e Web API Key).")
            }
            if (!response.isSuccessful) {
                error("RetroAchievements retornou HTTP ${response.code}.")
            }
            return response.body?.string().orEmpty()
        }
    }

    private fun normalizeMediaUrl(path: String): String {
        val clean = path.trim()
        if (clean.isBlank()) return ""
        return when {
            clean.startsWith("https://") || clean.startsWith("http://") -> clean
            clean.startsWith("/") -> "$mediaBase$clean"
            else -> "$mediaBase/$clean"
        }
    }
}
