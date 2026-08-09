package br.com.leorvergani.escalasoc.data.trocas

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Cobre os itens G/H da revisão 7K-3E-R2: o card/badge de notificações
 * pendentes usa SOMENTE `lidaEm == null` — nunca o histórico completo — e o
 * contador cai exatamente 1 por notificação marcada como lida.
 */
class TrocasUiStateTest {
    private fun notificacao(id: String, lidaEm: String?) = NotificacaoTroca(
        id = id,
        destinatarioLogin = "lvergani",
        equipeId = "soc",
        tipo = TipoNotificacaoTroca.TROCA_SOLICITADA,
        titulo = "Nova solicitação de troca",
        mensagem = "Alexandre Taborda quer trocar o turno do dia 2026-08-10 com você.",
        trocaId = "troca-$id",
        criadoPorLogin = "ataborda",
        criadoEm = "2026-08-07T23:44:00Z",
        lidaEm = lidaEm
    )

    // G) lidaEm == null -> conta como pendente; lidaEm != null -> não conta.
    @Test
    fun `notificacoesNaoLidas conta somente lidaEm nulo`() {
        val state = TrocasUiState(
            notificacoes = listOf(
                notificacao("1", null),
                notificacao("2", null),
                notificacao("3", "2026-08-07T23:50:00Z"),
                notificacao("4", null)
            )
        )
        assertEquals(3, state.notificacoesNaoLidas)
    }

    // H) 4 unread -> 4; 1 marcada lida -> 3.
    @Test
    fun `marcar uma notificacao como lida reduz o contador em exatamente 1`() {
        val quatroNaoLidas = TrocasUiState(notificacoes = (1..4).map { notificacao(it.toString(), null) })
        assertEquals(4, quatroNaoLidas.notificacoesNaoLidas)

        val umaLida = quatroNaoLidas.copy(
            notificacoes = quatroNaoLidas.notificacoes.map {
                if (it.id == "1") it.copy(lidaEm = "2026-08-07T23:50:00Z") else it
            }
        )
        assertEquals(3, umaLida.notificacoesNaoLidas)
    }

    @Test
    fun `todas lidas zera o contador`() {
        val state = TrocasUiState(notificacoes = (1..4).map { notificacao(it.toString(), "2026-08-07T23:50:00Z") })
        assertEquals(0, state.notificacoesNaoLidas)
    }
}
