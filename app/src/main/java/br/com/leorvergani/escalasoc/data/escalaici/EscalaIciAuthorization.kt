package br.com.leorvergani.escalasoc.data.escalaici

/**
 * Decisão pura (sem IO) de autorização — separada da autenticação de
 * propósito (seção 5 da FASE 7K-3C: "método de login != autorização").
 * `exigirAdmin` só é `true` no fluxo de Acesso administrativo; mesmo assim,
 * autenticar com sucesso não basta — o perfil precisa ser `ADMIN_SISTEMA`.
 */
sealed class DecisaoAutorizacao {
    data class Permitido(val usuario: UsuarioEscalaIci) : DecisaoAutorizacao()
    data class Negado(val motivo: String) : DecisaoAutorizacao()
}

fun autorizarAcesso(resolucao: ResolucaoUsuarioResult, exigirAdmin: Boolean): DecisaoAutorizacao = when (resolucao) {
    is ResolucaoUsuarioResult.Sucesso -> {
        val usuario = resolucao.usuario
        if (exigirAdmin && usuario.perfil != UsuarioEscalaIci.PerfilAdminSistema) {
            DecisaoAutorizacao.Negado("Esta conta não possui permissão para acesso administrativo.")
        } else {
            DecisaoAutorizacao.Permitido(usuario)
        }
    }
    ResolucaoUsuarioResult.EmailAusente,
    ResolucaoUsuarioResult.UsuarioNaoEncontrado ->
        DecisaoAutorizacao.Negado("Seu login não está cadastrado na escala.")
    ResolucaoUsuarioResult.UsuarioInativo ->
        DecisaoAutorizacao.Negado("Seu cadastro está inativo.")
    is ResolucaoUsuarioResult.ErroInesperado ->
        DecisaoAutorizacao.Negado("Não foi possível validar sua conta. Tente novamente.")
}
