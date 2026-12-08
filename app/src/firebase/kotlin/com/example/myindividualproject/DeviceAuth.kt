package com.example.myindividualproject

import android.content.Context
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.auth.UserProfileChangeRequest

internal fun deviceAuth(context: Context): AuthService = FirebaseSession(
    FirebaseApp.getApps(context).firstOrNull { it.name == FirebaseApp.DEFAULT_APP_NAME }
)

private class FirebaseSession(app: FirebaseApp?) : AuthService {
    private val projectId = app?.options?.projectId ?: app?.options?.applicationId
    private val auth = app?.let { FirebaseAuth.getInstance(it) }

    override val account: Account?
        get() {
            val user = auth?.currentUser ?: return null
            val email = user.email ?: return null
            return Account(checkNotNull(projectId), user.uid, email, user.displayName)
        }

    override fun request(action: AuthAction, email: String, password: String, complete: (Int?) -> Unit) {
        val service = auth
        if (service == null) {
            complete(unavailableMessage(action))
            return
        }
        service.setLanguageCode("ru")
        val task = when (action) {
            AuthAction.SIGN_IN -> service.signInWithEmailAndPassword(email, password)
            AuthAction.REGISTER -> service.createUserWithEmailAndPassword(email, password)
            AuthAction.RESET -> service.sendPasswordResetEmail(email)
        }
        task.addOnCompleteListener {
            complete(if (it.isSuccessful) null else errorMessage(action, it.exception))
        }
    }

    override fun signOut() {
        auth?.signOut()
    }

    override fun updateDisplayName(account: Account, name: String, complete: (Boolean) -> Unit) {
        val user = auth?.currentUser
        if (user == null || projectId != account.projectId || user.uid != account.uid) {
            complete(false)
            return
        }
        val update = UserProfileChangeRequest.Builder().setDisplayName(name).build()
        user.updateProfile(update).addOnCompleteListener { complete(it.isSuccessful) }
    }

    private fun errorMessage(action: AuthAction, error: Exception?): Int {
        val code = (error as? FirebaseAuthException)?.errorCode
        return when {
            error is FirebaseNetworkException -> R.string.auth_network
            error is FirebaseTooManyRequestsException || code == "ERROR_TOO_MANY_REQUESTS" ->
                R.string.auth_rate_limit
            code == "ERROR_OPERATION_NOT_ALLOWED" -> unavailableMessage(action)
            error is FirebaseAuthWeakPasswordException ||
                code in setOf("ERROR_WEAK_PASSWORD", "ERROR_PASSWORD_DOES_NOT_MEET_REQUIREMENTS") ->
                R.string.password_policy_error
            code == "ERROR_EMAIL_ALREADY_IN_USE" -> R.string.email_in_use
            code == "ERROR_INVALID_EMAIL" -> R.string.email_error
            action == AuthAction.SIGN_IN && code in setOf(
                "ERROR_INVALID_CREDENTIAL", "ERROR_INVALID_LOGIN_CREDENTIALS", "ERROR_WRONG_PASSWORD",
                "ERROR_USER_NOT_FOUND", "ERROR_USER_DISABLED"
            ) -> R.string.credentials_error
            else -> R.string.auth_service_error
        }
    }
}
