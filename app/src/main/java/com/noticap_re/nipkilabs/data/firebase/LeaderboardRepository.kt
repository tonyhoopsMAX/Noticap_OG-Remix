package com.noticap_re.nipkilabs.data.firebase

import android.content.Context
import androidx.annotation.Keep
import com.noticap_re.nipkilabs.R
import com.noticap_re.nipkilabs.data.LeaderboardEntry
import com.noticap_re.nipkilabs.data.LeaderboardPeriod
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.Query
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Keep
@IgnoreExtraProperties
data class LeaderboardEntryDoc(
    val userId: String = "",
    val displayName: String = "",
    val countryCode: String = "GLOBAL",
    val periodType: String = "DAY",
    val periodKey: String = "",
    val heldCount: Int = 0,
    val allowedCount: Int = 0,
    val focusMinutes: Int = 0,
    val streakDays: Int = 0,
    val publicEntry: Boolean = true,
)

/**
 * Firestore-backed Daily / Weekly / Monthly community leaderboard repository.
 * Every query/mutation uses the provisioned named Firestore database and requires Google Sign-In.
 */
class LeaderboardRepository(private val context: Context) {

    private val auth: FirebaseAuth get() = Firebase.auth
    private val db: FirebaseFirestore
        get() = FirebaseFirestore.getInstance(context.getString(R.string.firestore_database_id))

    fun periodKeyFor(period: LeaderboardPeriod, nowMs: Long = System.currentTimeMillis()): String {
        return when (period) {
            LeaderboardPeriod.DAY -> SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(nowMs))
            LeaderboardPeriod.WEEK -> {
                val cal = Calendar.getInstance().apply {
                    timeInMillis = nowMs
                    firstDayOfWeek = Calendar.MONDAY
                    minimalDaysInFirstWeek = 4
                }
                val week = cal.get(Calendar.WEEK_OF_YEAR).coerceIn(1, 53)
                val year = cal.get(Calendar.YEAR)
                "%04d-W%02d".format(Locale.US, year, week)
            }
            LeaderboardPeriod.MONTH -> SimpleDateFormat("yyyy-MM", Locale.US).format(Date(nowMs))
        }
    }

    suspend fun fetchLeaderboard(period: LeaderboardPeriod): Result<List<LeaderboardEntry>> {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            return Result.failure(IllegalStateException("Sign in with Google to view the leaderboard."))
        }
        val key = periodKeyFor(period)
        return try {
            val snap = db.collection(COLLECTION)
                .whereEqualTo("publicEntry", true)
                .whereEqualTo("periodKey", key)
                .orderBy("heldCount", Query.Direction.DESCENDING)
                .limit(50)
                .get()
                .await()
            val list = snap.documents.mapNotNull { doc ->
                val data = doc.data ?: return@mapNotNull null
                val ts = doc.getTimestamp(
                    "updatedAt",
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                )?.toDate()?.time ?: 0L
                LeaderboardEntry(
                    id = doc.id,
                    userId = data["userId"] as? String ?: "",
                    displayName = data["displayName"] as? String ?: "Calm User",
                    countryCode = data["countryCode"] as? String ?: "GLOBAL",
                    periodType = data["periodType"] as? String ?: period.firestorePeriodType,
                    periodKey = data["periodKey"] as? String ?: key,
                    heldCount = (data["heldCount"] as? Number)?.toInt() ?: 0,
                    allowedCount = (data["allowedCount"] as? Number)?.toInt() ?: 0,
                    focusMinutes = (data["focusMinutes"] as? Number)?.toInt() ?: 0,
                    streakDays = (data["streakDays"] as? Number)?.toInt() ?: 0,
                    publicEntry = data["publicEntry"] as? Boolean ?: true,
                    updatedAtMs = ts,
                )
            }
            Result.success(list)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val info = handleFirestoreError(e, OperationType.LIST, COLLECTION, auth)
            Result.failure(IllegalStateException(info.error, e))
        }
    }

    suspend fun syncScore(
        period: LeaderboardPeriod,
        nickname: String,
        countryCode: String,
        heldCount: Int,
        allowedCount: Int,
        focusMinutes: Int,
        streakDays: Int,
        publicEntry: Boolean,
    ): Result<LeaderboardEntry> {
        val user = auth.currentUser
        val uid = user?.uid
        if (uid.isNullOrBlank()) {
            return Result.failure(IllegalStateException("Sign in with Google first to sync your score."))
        }

        val cleanName = nickname.trim()
            .ifBlank { user.displayName?.trim().orEmpty() }
            .ifBlank { "Calm User" }
            .take(30)
            .let { if (it.length < 2) "${it}1" else it }
        val cleanCountry = countryCode.trim().uppercase(Locale.US)
            .ifBlank { "GLOBAL" }
            .take(10)
            .let { if (it.length < 2) "GLOBAL" else it }

        val key = periodKeyFor(period)
        val entryId = "${key}_$uid"
        val docRef = db.collection(COLLECTION).document(entryId)

        return try {
            val existing = docRef.get().await()
            val payload = hashMapOf<String, Any>(
                "displayName" to cleanName,
                "countryCode" to cleanCountry,
                "heldCount" to heldCount.coerceIn(0, 100_000),
                "allowedCount" to allowedCount.coerceIn(0, 100_000),
                "focusMinutes" to focusMinutes.coerceIn(0, 100_000),
                "streakDays" to streakDays.coerceIn(0, 3650),
                "publicEntry" to publicEntry,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (existing.exists()) {
                docRef.update(payload).await()
            } else {
                payload["userId"] = uid
                payload["periodType"] = period.firestorePeriodType
                payload["periodKey"] = key
                payload["createdAt"] = FieldValue.serverTimestamp()
                docRef.set(payload).await()
            }
            Result.success(
                LeaderboardEntry(
                    id = entryId,
                    userId = uid,
                    displayName = cleanName,
                    countryCode = cleanCountry,
                    periodType = period.firestorePeriodType,
                    periodKey = key,
                    heldCount = heldCount.coerceIn(0, 100_000),
                    allowedCount = allowedCount.coerceIn(0, 100_000),
                    focusMinutes = focusMinutes.coerceIn(0, 100_000),
                    streakDays = streakDays.coerceIn(0, 3650),
                    publicEntry = publicEntry,
                    updatedAtMs = System.currentTimeMillis(),
                ),
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val info = handleFirestoreError(e, OperationType.WRITE, "$COLLECTION/$entryId", auth)
            Result.failure(IllegalStateException(info.error, e))
        }
    }

    suspend fun deleteOwnEntry(period: LeaderboardPeriod): Result<Unit> {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            return Result.failure(IllegalStateException("Sign in with Google first."))
        }
        val key = periodKeyFor(period)
        val entryId = "${key}_$uid"
        return try {
            db.collection(COLLECTION).document(entryId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val info = handleFirestoreError(e, OperationType.DELETE, "$COLLECTION/$entryId", auth)
            Result.failure(IllegalStateException(info.error, e))
        }
    }

    companion object {
        const val COLLECTION = "leaderboard_entries"
    }
}
