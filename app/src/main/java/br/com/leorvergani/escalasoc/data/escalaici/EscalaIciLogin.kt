package br.com.leorvergani.escalasoc.data.escalaici

/**
 * Normalização única de `email → login`, compatível com `loginDoAuth()`
 * das Firestore Rules do Escala-ICI (`request.auth.token.email.lower().split('@')[0]`).
 * Não inventar transformações extras (trim de caracteres internos, remoção
 * de ponto/hífen etc.) — precisa produzir sempre o mesmo valor que as Rules.
 */
object EscalaIciLogin {
    fun normalize(email: String): String = email.trim().lowercase().substringBefore("@")
}
