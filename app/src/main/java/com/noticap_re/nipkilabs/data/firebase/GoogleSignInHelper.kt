package com.noticap_re.nipkilabs.data.firebase

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.noticap_re.nipkilabs.R
import com.noticap_re.nipkilabs.data.AuthUserSummary
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

/**
 * Tail-recursive activity unwrap so Credential Manager always receives the real Activity.
 */
tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

/**
 * Google Sign-In helper via Android Jetpack Credential Manager + Firebase Auth.
 * Strictly zero anonymous/email-password auth.
 */
object GoogleSignInHelper {
    private const val TAG = "GoogleSignInHelper"

    fun currentUserSummary(auth: FirebaseAuth = Firebase.auth): AuthUserSummary? {
        val user = auth.currentUser ?: return null
        return AuthUserSummary(
            uid = user.uid,
            displayName = user.displayName?.takeIf { it.isNotBlank() } ?: "Calm Competitor",
            email = user.email,
            photoUrl = user.photoUrl?.toString(),
        )
    }

    suspend fun signInWithGoogle(context: Context): Result<AuthUserSummary> {
        val activity = context.findActivity()
            ?: return Result.failure(IllegalStateException("Google Sign-In needs an active screen."))
        val clientId = runCatching { context.getString(R.string.default_web_client_id) }.getOrNull().orEmpty()
        if (clientId.isBlank()) {
            return Result.failure(IllegalStateException("Google OAuth web client ID is not configured."))
        }

        val credentialManager = CredentialManager.create(activity)
        val googleOption = GetSignInWithGoogleOption.Builder(clientId).build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(googleOption)
            .build()

        return try {
            val response = credentialManager.getCredential(
                request = request,
                context = activity,
            )
            val cred = response.credential
            if (cred is CustomCredential &&
                cred.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
            ) {
                val googleCred = GoogleIdTokenCredential.createFrom(cred.data)
                val firebaseCred = GoogleAuthProvider.getCredential(googleCred.idToken, null)
                val authResult = Firebase.auth.signInWithCredential(firebaseCred).await()
                val user = authResult.user
                    ?: return Result.failure(IllegalStateException("Sign-in succeeded without a user record."))
                Result.success(
                    AuthUserSummary(
                        uid = user.uid,
                        displayName = user.displayName?.takeIf { it.isNotBlank() } ?: "Calm Competitor",
                        email = user.email,
                        photoUrl = user.photoUrl?.toString(),
                    ),
                )
            } else {
                Result.failure(IllegalStateException("Unexpected credential type returned."))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: GetCredentialCancellationException) {
            Result.failure(IllegalStateException("Sign-in canceled."))
        } catch (e: NoCredentialException) {
            Result.failure(IllegalStateException("No Google account found on this device."))
        } catch (e: GetCredentialException) {
            Log.e(TAG, "Credential Manager sign-in failed", e)
            Result.failure(IllegalStateException(e.localizedMessage ?: "Google Sign-In unavailable."))
        } catch (e: GoogleIdTokenParsingException) {
            Log.e(TAG, "Invalid Google ID token", e)
            Result.failure(IllegalStateException("Invalid Google ID token received."))
        } catch (e: Exception) {
            Log.e(TAG, "Firebase credential sign-in failed", e)
            Result.failure(e)
        }
    }

    suspend fun signOut(context: Context) {
        withContext(NonCancellable) {
            Firebase.auth.signOut()
            runCatching {
                CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest())
            }
        }
    }
}
