package com.cs407.fridgelens.data.auth

import android.content.Context
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import com.cs407.fridgelens.R
import com.cs407.fridgelens.data.remote.FirestorePaths
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

/** How a password-reset request ended, as the sign-in screen needs to tell the user. */
enum class PasswordResetResult { Sent, InvalidEmail, Network, Failed }

/** The signed-in account, as the Settings tab shows it. */
data class Account(val name: String?, val email: String?)

/** Sign-in with email or Google through Firebase Authentication. */
class AuthRepository(
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance(),
) {
    val currentUser: FirebaseUser? get() = auth.currentUser

    /** Emits the signed-in user, or null when signed out. */
    val authState: Flow<FirebaseUser?> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { trySend(it.currentUser) }
        auth.addAuthStateListener(listener)
        awaitClose { auth.removeAuthStateListener(listener) }
    }

    /** The signed-in account's name and email, or null when signed out. */
    val account: Flow<Account?> = authState.map { user ->
        user?.let { Account(name = it.displayName?.takeIf { n -> n.isNotBlank() }, email = it.email) }
    }

    suspend fun signUpWithEmail(name: String, email: String, password: String): Result<FirebaseUser> =
        runCatching {
            val user = requireNotNull(
                auth.createUserWithEmailAndPassword(email.trim(), password).await().user
            )
            val displayName = name.trim().ifEmpty { email.trim().substringBefore('@') }
            // The app leaves the sign-in screens as soon as the user exists, which can
            // cancel the caller's scope; finish the profile writes regardless.
            withContext(NonCancellable) {
                user.updateProfile(
                    UserProfileChangeRequest.Builder().setDisplayName(displayName).build()
                ).await()
                saveUserDoc(user, displayName)
            }
            user
        }

    suspend fun signInWithEmail(email: String, password: String): Result<FirebaseUser> =
        runCatching {
            val user = requireNotNull(
                auth.signInWithEmailAndPassword(email.trim(), password).await().user
            )
            withContext(NonCancellable) { saveUserDoc(user) }
            user
        }

    /**
     * Asks Firebase to email [email] a link for choosing a new password. An address with no
     * account counts as [PasswordResetResult.Sent], so the screen never reveals who has signed up.
     */
    suspend fun sendPasswordReset(email: String): PasswordResetResult =
        try {
            auth.sendPasswordResetEmail(email.trim()).await()
            PasswordResetResult.Sent
        } catch (e: CancellationException) {
            throw e
        } catch (e: FirebaseAuthInvalidUserException) {
            PasswordResetResult.Sent
        } catch (e: FirebaseAuthInvalidCredentialsException) {
            PasswordResetResult.InvalidEmail
        } catch (e: FirebaseNetworkException) {
            PasswordResetResult.Network
        } catch (e: Exception) {
            PasswordResetResult.Failed
        }

    /** [activityContext] must be an Activity (LocalContext.current in Compose). */
    suspend fun signInWithGoogle(activityContext: Context): Result<FirebaseUser> =
        runCatching {
            val googleIdOption = GetGoogleIdOption.Builder()
                .setServerClientId(activityContext.getString(R.string.default_web_client_id))
                .setFilterByAuthorizedAccounts(false)
                .build()
            val request = GetCredentialRequest.Builder()
                .addCredentialOption(googleIdOption)
                .build()
            val credential = CredentialManager.create(activityContext)
                .getCredential(activityContext, request)
                .credential
            require(
                credential is CustomCredential &&
                    credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
            ) { "Unexpected credential type" }

            val idToken = GoogleIdTokenCredential.createFrom(credential.data).idToken
            val user = requireNotNull(
                auth.signInWithCredential(GoogleAuthProvider.getCredential(idToken, null)).await().user
            )
            withContext(NonCancellable) { saveUserDoc(user) }
            user
        }

    suspend fun signOut(context: Context) {
        auth.signOut()
        // Also forget the Google account choice so the picker shows next time.
        runCatching {
            CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest())
        }
    }

    /** Creates or updates users/{uid}. Merge keeps householdId, which the household repository sets. */
    private suspend fun saveUserDoc(user: FirebaseUser, displayName: String? = null) {
        val data = mapOf(
            "displayName" to (displayName ?: user.displayName ?: user.email.orEmpty()),
            "email" to user.email,
            "lastSignInAt" to FieldValue.serverTimestamp(),
        )
        db.document(FirestorePaths.user(user.uid)).set(data, SetOptions.merge()).await()
    }
}
