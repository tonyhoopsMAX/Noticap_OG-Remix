package com.noticap_re.nipkilabs.data.firebase

import android.content.Context
import android.os.Build
import com.noticap_re.nipkilabs.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await

data class CloudBackupSummary(
    val appCount: Int,
    val deviceLabel: String,
    val updatedAtMs: Long,
    val jsonPayload: String,
)

/**
 * Private per-user Firestore backup/restore under `/users/{uid}/backups/latest`.
 * Uses the provisioned named Firestore database and requires Google Sign-In.
 */
class CloudBackupHelper(private val context: Context) {

    private val auth: FirebaseAuth get() = Firebase.auth
    private val db: FirebaseFirestore
        get() = FirebaseFirestore.getInstance(context.getString(R.string.firestore_database_id))

    suspend fun uploadBackup(jsonPayload: String, appCount: Int): Result<CloudBackupSummary> {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            return Result.failure(IllegalStateException("Sign in with Google first to save a cloud backup."))
        }
        if (jsonPayload.length > 450_000) {
            return Result.failure(IllegalStateException("Backup payload exceeds 450 KB limit."))
        }

        val deviceLabel = "${Build.MANUFACTURER} ${Build.MODEL}".trim().ifBlank { "Android device" }.take(80)
        val docRef = db.collection("users").document(uid).collection("backups").document(DOC_ID)

        return try {
            val existing = docRef.get().await()
            val payload = hashMapOf<String, Any>(
                "jsonPayload" to jsonPayload,
                "appCount" to appCount.coerceIn(0, 5000),
                "deviceLabel" to deviceLabel,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (existing.exists()) {
                docRef.update(payload).await()
            } else {
                payload["userId"] = uid
                payload["createdAt"] = FieldValue.serverTimestamp()
                docRef.set(payload).await()
            }
            Result.success(
                CloudBackupSummary(
                    appCount = appCount.coerceIn(0, 5000),
                    deviceLabel = deviceLabel,
                    updatedAtMs = System.currentTimeMillis(),
                    jsonPayload = jsonPayload,
                ),
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val info = handleFirestoreError(e, OperationType.WRITE, "users/$uid/backups/$DOC_ID", auth)
            Result.failure(IllegalStateException(info.error, e))
        }
    }

    suspend fun fetchLatestBackup(): Result<CloudBackupSummary?> {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            return Result.failure(IllegalStateException("Sign in with Google first to restore from cloud."))
        }
        val docRef = db.collection("users").document(uid).collection("backups").document(DOC_ID)
        return try {
            val doc = docRef.get().await()
            if (!doc.exists()) return Result.success(null)
            val data = doc.data ?: return Result.success(null)
            val ts = doc.getTimestamp(
                "updatedAt",
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
            )?.toDate()?.time ?: 0L
            Result.success(
                CloudBackupSummary(
                    appCount = (data["appCount"] as? Number)?.toInt() ?: 0,
                    deviceLabel = data["deviceLabel"] as? String ?: "Android device",
                    updatedAtMs = ts,
                    jsonPayload = data["jsonPayload"] as? String ?: "",
                ),
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val info = handleFirestoreError(e, OperationType.GET, "users/$uid/backups/$DOC_ID", auth)
            Result.failure(IllegalStateException(info.error, e))
        }
    }

    companion object {
        private const val DOC_ID = "latest"
    }
}
