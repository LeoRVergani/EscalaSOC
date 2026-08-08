package br.com.leorvergani.escalasoc.data.escalaici

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser

/**
 * Sessão Firebase Auth e-mail+senha, usada só pelo caminho de teste/staging
 * (botão "Firebase ICI (teste)" em LoginScreen, `BuildConfig.DEBUG`). Não
 * substitui MSAL — ver seção 9/10 do prompt mestre da migração.
 */
class EscalaIciAuthManager(
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
) {
    suspend fun signIn(email: String, senha: String): Result<FirebaseUser> = runCatching {
        EscalaIciFirebaseConfig.configureIfNeeded()
        val result = auth.signInWithEmailAndPassword(email.trim(), senha).awaitTask()
        result.user ?: error("Login sem usuário retornado.")
    }

    fun currentUser(): FirebaseUser? = auth.currentUser

    fun signOut() {
        auth.signOut()
    }
}
