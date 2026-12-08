package com.example.myindividualproject

import android.content.Context

@Suppress("UNUSED_PARAMETER")
internal fun deviceAuth(context: Context): AuthService = GuestAuth

private object GuestAuth : AuthService {
    override val account: Account? get() = null

    override fun request(action: AuthAction, email: String, password: String, complete: (Int?) -> Unit) {
        complete(unavailableMessage(action))
    }

    override fun signOut() = Unit

    override fun updateDisplayName(account: Account, name: String, complete: (Boolean) -> Unit) =
        complete(false)
}
