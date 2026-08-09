package br.com.leorvergani.escalasoc.data.escalaici

import org.junit.Assert.assertTrue
import org.junit.Test

class EscalaIciAuthorizationTest {
    private fun usuario(perfil: String?) = UsuarioEscalaIci(
        login = "analista01",
        nome = "Analista Um",
        email = "analista01@ici.tec.br",
        cargo = "Analista",
        equipeId = "soc",
        nivelHierarquico = 10,
        turnoPadrao = "M",
        ativo = true,
        perfil = perfil,
        escopo = "EQUIPE"
    )

    @Test
    fun `login Microsoft com qualquer perfil valido e permitido (nao exige admin)`() {
        val decisao = autorizarAcesso(
            ResolucaoUsuarioResult.Sucesso(usuario("ANALISTA_SOC")),
            exigirAdmin = false
        )
        assertTrue(decisao is DecisaoAutorizacao.Permitido)
    }

    @Test
    fun `acesso administrativo com perfil ADMIN_SISTEMA e permitido`() {
        val decisao = autorizarAcesso(
            ResolucaoUsuarioResult.Sucesso(usuario(UsuarioEscalaIci.PerfilAdminSistema)),
            exigirAdmin = true
        )
        assertTrue(decisao is DecisaoAutorizacao.Permitido)
    }

    @Test
    fun `acesso administrativo com perfil ANALISTA_SOC e negado`() {
        val decisao = autorizarAcesso(
            ResolucaoUsuarioResult.Sucesso(usuario("ANALISTA_SOC")),
            exigirAdmin = true
        )
        assertTrue(decisao is DecisaoAutorizacao.Negado)
    }

    @Test
    fun `acesso administrativo com perfil GESTOR_EQUIPE e negado`() {
        val decisao = autorizarAcesso(
            ResolucaoUsuarioResult.Sucesso(usuario("GESTOR_EQUIPE")),
            exigirAdmin = true
        )
        assertTrue(decisao is DecisaoAutorizacao.Negado)
    }

    @Test
    fun `metodo de login email-senha nao concede admin sozinho`() {
        // Mesmo autenticando com sucesso via e-mail+senha (exigirAdmin=true,
        // o único caso em que Email/Password é usado), perfil != ADMIN_SISTEMA
        // continua negado — autenticação não é autorização (seção 5).
        val decisao = autorizarAcesso(
            ResolucaoUsuarioResult.Sucesso(usuario("ANALISTA_SOC")),
            exigirAdmin = true
        )
        assertTrue(decisao is DecisaoAutorizacao.Negado)
    }

    @Test
    fun `usuario nao encontrado e negado independente de exigirAdmin`() {
        val decisao = autorizarAcesso(ResolucaoUsuarioResult.UsuarioNaoEncontrado, exigirAdmin = false)
        assertTrue(decisao is DecisaoAutorizacao.Negado)
    }

    @Test
    fun `usuario inativo e negado mesmo com perfil ADMIN_SISTEMA`() {
        val decisao = autorizarAcesso(ResolucaoUsuarioResult.UsuarioInativo, exigirAdmin = true)
        assertTrue(decisao is DecisaoAutorizacao.Negado)
    }

    @Test
    fun `erro inesperado e tratado como negado, nunca lancado`() {
        val decisao = autorizarAcesso(ResolucaoUsuarioResult.ErroInesperado(RuntimeException()), exigirAdmin = false)
        assertTrue(decisao is DecisaoAutorizacao.Negado)
    }
}
