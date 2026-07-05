package br.com.leorvergani.escalasoc.data.session

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

object UserSession {
    var userEmail by mutableStateOf<String?>(null)
        private set

    var userDisplayName by mutableStateOf<String?>(null)
        private set

    val isLoggedIn: Boolean
        get() = !userEmail.isNullOrBlank()

    fun restore(storage: UserSessionStorage) {
        userEmail = storage.userEmail
        userDisplayName = storage.userDisplayName
    }

    fun update(email: String, displayName: String?) {
        userEmail = email
        userDisplayName = displayName?.takeIf { it.isNotBlank() }
    }

    fun clear() {
        userEmail = null
        userDisplayName = null
    }
}
