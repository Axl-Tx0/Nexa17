package com.example.data.repository

import android.content.Context
import android.util.Log
import androidx.annotation.Keep
import com.example.R
import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.Exclude
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.ServerTimestamp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

private const val TAG = "UserProfileRepository"

@Keep
@IgnoreExtraProperties
data class UserProfile(
    val uid: String = "",
    val email: String = "",
    val displayName: String = "",
    val photoUrl: String? = null,
    val role: String = ROLE_USER,
    val watermarkEnabled: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    @get:Exclude
    val isAdminRole: Boolean
        get() = role.equals(ROLE_ADMIN, ignoreCase = true)

    companion object {
        const val ROLE_ADMIN = "admin"
        const val ROLE_USER = "user"
    }
}

class UserProfileRepository(private val appContext: Context) {

    companion object {
        const val ADMIN_EMAIL = "axeldelvalle737@gmail.com"

        fun isVerifiedAdminAccount(user: FirebaseUser?): Boolean {
            if (user == null) return false
            val email = user.email?.trim().orEmpty()
            return user.isEmailVerified && email.equals(ADMIN_EMAIL, ignoreCase = true)
        }
    }

    private val db: FirebaseFirestore by lazy {
        val dbId = appContext.getString(R.string.firestore_database_id)
        FirebaseFirestore.getInstance(dbId)
    }

    suspend fun syncSignedInUserProfile(user: FirebaseUser): Result<UserProfile> {
        val uid = user.uid
        val email = user.email?.trim().orEmpty().ifBlank { "usuario@nexa17.app" }
        val displayName = user.displayName?.trim()?.take(120)
            ?.ifBlank { email.substringBefore('@').take(120) }
            ?: email.substringBefore('@').take(120)
        val photoUrl = user.photoUrl?.toString()?.take(512)?.takeIf { it.isNotBlank() }
        val isVerifiedAdmin = isVerifiedAdminAccount(user)
        val desiredRole = if (isVerifiedAdmin) UserProfile.ROLE_ADMIN else UserProfile.ROLE_USER
        val desiredWatermark = !isVerifiedAdmin

        return try {
            if (isVerifiedAdmin) {
                val adminRef = db.collection("admins").document(uid)
                val adminSnap = adminRef.get().await()
                if (!adminSnap.exists()) {
                    adminRef.set(
                        mapOf(
                            "uid" to uid,
                            "email" to email,
                            "grantedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }

            val userRef = db.collection("users").document(uid)
            val userSnap = userRef.get().await()
            if (!userSnap.exists()) {
                val createPayload = mutableMapOf<String, Any>(
                    "uid" to uid,
                    "email" to email,
                    "displayName" to displayName,
                    "role" to desiredRole,
                    "watermarkEnabled" to desiredWatermark,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (photoUrl != null) {
                    createPayload["photoUrl"] = photoUrl
                }
                userRef.set(createPayload).await()
            } else {
                val updatePayload = mutableMapOf<String, Any>(
                    "email" to email,
                    "displayName" to displayName,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (photoUrl != null) {
                    updatePayload["photoUrl"] = photoUrl
                }
                if (isVerifiedAdmin) {
                    updatePayload["role"] = UserProfile.ROLE_ADMIN
                    updatePayload["watermarkEnabled"] = false
                }
                userRef.update(updatePayload).await()
            }

            val savedSnap = userRef.get().await()
            val profile = savedSnap.toObject(
                UserProfile::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ) ?: UserProfile(
                uid = uid,
                email = email,
                displayName = displayName,
                photoUrl = photoUrl,
                role = desiredRole,
                watermarkEnabled = desiredWatermark
            )
            Result.success(profile)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val op = if (isVerifiedAdmin) OperationType.WRITE else OperationType.UPDATE
            handleFirestoreError(e, op, "users/$uid")
            Log.w(TAG, "Profile sync warning for $uid", e)
            Result.failure(e)
        }
    }

    fun observeUserProfile(uid: String): Flow<UserProfile?> = callbackFlow {
        val path = "users/$uid"
        val registration = db.collection("users")
            .document(uid)
            .addSnapshotListener(MetadataChanges.EXCLUDE) { snapshot, error ->
                if (error != null) {
                    handleFirestoreError(error, OperationType.GET, path)
                    close(error)
                    return@addSnapshotListener
                }
                val profile = snapshot?.takeIf { it.exists() }?.toObject(
                    UserProfile::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
                trySend(profile)
            }
        awaitClose {
            registration.remove()
        }
    }

    fun resolveFirestoreException(t: Throwable): FirebaseFirestoreException? {
        return generateSequence(t) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
    }
}
