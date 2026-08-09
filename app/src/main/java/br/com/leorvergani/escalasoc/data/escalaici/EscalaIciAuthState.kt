package br.com.leorvergani.escalasoc.data.escalaici

/**
 * Estados explícitos do fluxo de autenticação Firebase novo (seção 20 da
 * FASE 7K-3C) — evita combinações impossíveis de booleans soltos
 * (isLoading/hasError/isAdmin/...).
 */
sealed class EscalaIciAuthState {
    data object Idle : EscalaIciAuthState()
    data object AuthenticatingMicrosoft : EscalaIciAuthState()
    data object AuthenticatingAdmin : EscalaIciAuthState()
    data object ResolvingUser : EscalaIciAuthState()
    data class Authenticated(val usuario: UsuarioEscalaIci) : EscalaIciAuthState()
    data object AuthenticationCancelled : EscalaIciAuthState()
    data class AuthenticationFailed(val mensagem: String) : EscalaIciAuthState()
    data class AuthorizationDenied(val mensagem: String) : EscalaIciAuthState()
    data object ConfigurationMissing : EscalaIciAuthState()
}
