package com.example.myindividualproject

import androidx.annotation.StringRes

internal data class Account(val projectId: String, val uid: String, val email: String, val displayName: String?)
internal enum class AuthAction { SIGN_IN, REGISTER, RESET }

internal interface AuthService {
    val account: Account?
    fun request(action: AuthAction, email: String, password: String, complete: (Int?) -> Unit)
    fun updateDisplayName(account: Account, name: String, complete: (Boolean) -> Unit)
    fun signOut()
}

@StringRes
internal fun unavailableMessage(action: AuthAction): Int =
    if (action == AuthAction.RESET) R.string.reset_unavailable else R.string.auth_unavailable
