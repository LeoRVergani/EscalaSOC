package br.com.leorvergani.escalasoc.data.escalaici

/**
 * Resolvedor único `e-mail autenticado → usuarios/{login}`, reaproveitado por
 * qualquer provedor Firebase Auth (Microsoft, e-mail+senha administrativo,
 * ou o botão de teste). Autenticação (quem é) e autorização (o que pode
 * fazer) são responsabilidades separadas — este resolvedor só responde "quem
 * é"; autorização por perfil é decidida por quem o chama.
 */
sealed class ResolucaoUsuarioResult {
    data class Sucesso(val usuario: UsuarioEscalaIci) : ResolucaoUsuarioResult()
    data object EmailAusente : ResolucaoUsuarioResult()
    data object UsuarioNaoEncontrado : ResolucaoUsuarioResult()
    data object UsuarioInativo : ResolucaoUsuarioResult()
    data class ErroInesperado(val causa: Throwable) : ResolucaoUsuarioResult()
}

class UsuarioAutenticadoResolver(
    private val getUsuario: suspend (String) -> Result<UsuarioEscalaIci?> = { login ->
        UsuarioEscalaIciRepository().getUsuario(login)
    }
) {
    suspend fun resolve(email: String?): ResolucaoUsuarioResult {
        val normalizedEmail = email?.trim()?.takeIf { it.isNotBlank() } ?: return ResolucaoUsuarioResult.EmailAusente
        val login = EscalaIciLogin.normalize(normalizedEmail)
        val usuario = getUsuario(login).fold(
            onSuccess = { it },
            onFailure = { return ResolucaoUsuarioResult.ErroInesperado(it) }
        ) ?: return ResolucaoUsuarioResult.UsuarioNaoEncontrado
        if (!usuario.ativo) return ResolucaoUsuarioResult.UsuarioInativo
        return ResolucaoUsuarioResult.Sucesso(usuario)
    }
}
