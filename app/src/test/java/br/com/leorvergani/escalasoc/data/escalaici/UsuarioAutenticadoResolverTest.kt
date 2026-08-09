package br.com.leorvergani.escalasoc.data.escalaici

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class UsuarioAutenticadoResolverTest {
    private fun usuario(
        login: String = "analista01",
        ativo: Boolean = true,
        perfil: String? = "ANALISTA_SOC"
    ) = UsuarioEscalaIci(
        login = login,
        nome = "Analista Um",
        email = "$login@ici.tec.br",
        cargo = "Analista",
        equipeId = "soc",
        nivelHierarquico = 10,
        turnoPadrao = "M",
        ativo = ativo,
        perfil = perfil,
        escopo = "EQUIPE"
    )

    @Test
    fun `email nulo retorna EmailAusente`() = runBlocking {
        val resolver = UsuarioAutenticadoResolver { Result.success(usuario()) }
        assertEquals(ResolucaoUsuarioResult.EmailAusente, resolver.resolve(null))
    }

    @Test
    fun `email em branco retorna EmailAusente`() = runBlocking {
        val resolver = UsuarioAutenticadoResolver { Result.success(usuario()) }
        assertEquals(ResolucaoUsuarioResult.EmailAusente, resolver.resolve("   "))
    }

    @Test
    fun `usuario nao encontrado retorna UsuarioNaoEncontrado`() = runBlocking {
        val resolver = UsuarioAutenticadoResolver { Result.success(null) }
        assertEquals(ResolucaoUsuarioResult.UsuarioNaoEncontrado, resolver.resolve("analista01@ici.tec.br"))
    }

    @Test
    fun `usuario inativo retorna UsuarioInativo`() = runBlocking {
        val resolver = UsuarioAutenticadoResolver { Result.success(usuario(ativo = false)) }
        assertEquals(ResolucaoUsuarioResult.UsuarioInativo, resolver.resolve("analista01@ici.tec.br"))
    }

    @Test
    fun `usuario ativo retorna Sucesso com login resolvido pelo email, nao pelo uid`() = runBlocking {
        var loginConsultado: String? = null
        val resolver = UsuarioAutenticadoResolver { login ->
            loginConsultado = login
            Result.success(usuario(login = login))
        }
        val resultado = resolver.resolve("ANALISTA01@ici.tec.br")
        assertEquals("analista01", loginConsultado)
        assertTrue(resultado is ResolucaoUsuarioResult.Sucesso)
    }

    @Test
    fun `falha do repositorio retorna ErroInesperado`() = runBlocking {
        val causa = RuntimeException("Firestore indisponível")
        val resolver = UsuarioAutenticadoResolver { Result.failure(causa) }
        val resultado = resolver.resolve("analista01@ici.tec.br")
        assertTrue(resultado is ResolucaoUsuarioResult.ErroInesperado)
        assertEquals(causa, (resultado as ResolucaoUsuarioResult.ErroInesperado).causa)
    }
}
