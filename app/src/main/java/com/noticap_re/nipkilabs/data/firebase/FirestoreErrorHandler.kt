package com.noticap_re.nipkilabs.data.firebase

import android.util.Log
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestoreException

enum class OperationType {
    CREATE,
    UPDATE,
    DELETE,
    GET,
    LIST,
    WRITE,
}

data class FirestoreErrorInfo(
    val error: String,
    val operationType: OperationType,
    val path: String?,
    val userId: String?,
)

fun handleFirestoreError(
    error: Throwable,
    operationType: OperationType,
    path: String?,
    auth: FirebaseAuth = FirebaseAuth.getInstance(),
): FirestoreErrorInfo {
    val user = auth.currentUser
    val code = (error as? FirebaseFirestoreException)?.code?.name ?: error::class.java.simpleName
    val info = FirestoreErrorInfo(
        error = "$code: ${error.localizedMessage ?: error.message ?: "Unknown Firestore error"}",
        operationType = operationType,
        path = path,
        userId = user?.uid,
    )
    Log.e("FirestoreError", "[$operationType @ ${path ?: "<query>"}] uid=${info.userId ?: "unauth"} -> ${info.error}", error)
    return info
}
