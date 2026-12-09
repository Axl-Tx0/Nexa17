package com.example.data.repository

import android.content.Context
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.GetCredentialResponse
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

private const val TAG = "AuthRepository"

class AuthRepository(private val appContext: Context) {

    private fun getFirebaseAuthOrNull(): FirebaseAuth? = runCatching {
        if (FirebaseApp.getApps(appContext).isEmpty()) {
            FirebaseApp.initializeApp(appContext)
        }
        if (FirebaseApp.getApps(appContext).isEmpty()) null else FirebaseAuth.getInstance()
    }.getOrNull()

    private fun resolveDefaultWebClientId(): String {
        val resId = appContext.resources.getIdentifier(
            "default_web_client_id",
            "string",
            appContext.packageName
        )
        if (resId != 0) {
            val value = runCatching { appContext.getString(resId) }.getOrDefault("").trim()
            if (value.isNotBlank()) return value
        }
        throw IllegalStateException(
            "Falta configurar google-services.json (GOOGLE_SERVICES_JSON) para iniciar sesión con Google."
        )
    }

    private val credentialManager: CredentialManager by lazy {
        CredentialManager.create(appContext)
    }

    val currentUser: FirebaseUser?
        get() = getFirebaseAuthOrNull()?.currentUser

    val authState: Flow<FirebaseUser?> = callbackFlow {
        val firebaseAuth = getFirebaseAuthOrNull()
        if (firebaseAuth == null) {
            trySend(null)
            awaitClose { }
            return@callbackFlow
        }
        val listener = FirebaseAuth.AuthStateListener { instance ->
            trySend(instance.currentUser)
        }
        firebaseAuth.addAuthStateListener(listener)
        trySend(firebaseAuth.currentUser)
        awaitClose {
            firebaseAuth.removeAuthStateListener(listener)
        }
    }

    suspend fun attemptSilentSignIn(activityContext: Context): Result<FirebaseUser?> {
        val firebaseAuth = getFirebaseAuthOrNull() ?: return Result.success(null)
        if (firebaseAuth.currentUser != null) return Result.success(firebaseAuth.currentUser)
        return try {
            val webClientId = resolveDefaultWebClientId()
            val googleIdOption = GetGoogleIdOption.Builder()
                .setFilterByAuthorizedAccounts(true)
                .setServerClientId(webClientId)
                .setAutoSelectEnabled(true)
                .build()

            val request = GetCredentialRequest.Builder()
                .addCredentialOption(googleIdOption)
                .build()

            val result = credentialManager.getCredential(
                request = request,
                context = activityContext
            )
            val user = exchangeCredentialForFirebaseUser(firebaseAuth, result)
            Result.success(user)
        } catch (e: CancellationException) {
            throw e
        } catch (_: NoCredentialException) {
            Result.success(null)
        } catch (_: GetCredentialCancellationException) {
            Result.success(null)
        } catch (t: Throwable) {
            Log.d(TAG, "Silent Google Sign-In unavailable: ${t.message}")
            Result.success(null)
        }
    }

    suspend fun signInWithGoogle(activityContext: Context): Result<FirebaseUser> {
        return try {
            val firebaseAuth = getFirebaseAuthOrNull()
                ?: throw IllegalStateException("Falta configurar google-services.json (GOOGLE_SERVICES_JSON) en este compilado.")
            val webClientId = resolveDefaultWebClientId()
            val signInWithGoogleOption = GetSignInWithGoogleOption.Builder(webClientId)
                .build()

            val request = GetCredentialRequest.Builder()
                .addCredentialOption(signInWithGoogleOption)
                .build()

            val response = credentialManager.getCredential(
                request = request,
                context = activityContext
            )
            val user = exchangeCredentialForFirebaseUser(firebaseAuth, response)
            Result.success(user)
        } catch (e: CancellationException) {
            throw e
        } catch (e: GetCredentialCancellationException) {
            Log.w(TAG, "Google Sign-In cancelled by user or Play Services configuration", e)
            Result.failure(
                IllegalStateException("Inicio de sesión cancelado. Selecciona una cuenta de Google para continuar.")
            )
        } catch (e: GetCredentialException) {
            Log.e(TAG, "Google Credential Manager failed", e)
            Result.failure(
                IllegalStateException(e.errorMessage?.toString() ?: "No se pudo iniciar sesión con Google.")
            )
        } catch (t: Throwable) {
            Log.e(TAG, "Firebase Auth sign-in failed", t)
            Result.failure(
                IllegalStateException(t.localizedMessage ?: "Error al autenticar con Google.")
            )
        }
    }

    private suspend fun exchangeCredentialForFirebaseUser(
        firebaseAuth: FirebaseAuth,
        response: GetCredentialResponse
    ): FirebaseUser {
        val credential = response.credential
        if (credential is CustomCredential &&
            credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
        ) {
            val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(credential.data)
            val firebaseCredential = GoogleAuthProvider.getCredential(googleIdTokenCredential.idToken, null)
            val authResult = firebaseAuth.signInWithCredential(firebaseCredential).await()
            return authResult.user
                ?: throw IllegalStateException("Firebase Auth no devolvió un usuario válido.")
        }
        throw IllegalStateException("Tipo de credencial de Google no compatible.")
    }

    suspend fun signOut() {
        withContext(NonCancellable) {
            runCatching {
                credentialManager.clearCredentialState(ClearCredentialStateRequest())
            }
            getFirebaseAuthOrNull()?.signOut()
        }
    }
}
