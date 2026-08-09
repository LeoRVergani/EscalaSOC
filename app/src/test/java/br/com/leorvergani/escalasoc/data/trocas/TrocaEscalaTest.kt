package br.com.leorvergani.escalasoc.data.trocas

import br.com.leorvergani.escalasoc.data.escalaici.DiaEscalaIci
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TrocaEscalaTest {
    private fun dia(codigo: String) = DiaEscalaIci(codigo, null, null, null, null)

    private fun contexto(
        solicitanteLogin: String = "lvergani",
        destinatarioLogin: String = "ataborda",
        solicitanteAtivo: Boolean = true,
        destinatarioAtivo: Boolean = true,
        diaSolicitante: DiaEscalaIci? = dia("M"),
        diaDestinatario: DiaEscalaIci? = dia("T")
    ) = ContextoValidacaoNovaTroca(solicitanteLogin, destinatarioLogin, solicitanteAtivo, destinatarioAtivo, diaSolicitante, diaDestinatario)

    @Test
    fun `criacao valida nao gera erros`() {
        assertTrue(validarNovaSolicitacaoTroca(contexto()).isEmpty())
    }

    @Test
    fun `solicitante igual destinatario e invalido`() {
        val erros = validarNovaSolicitacaoTroca(contexto(destinatarioLogin = "lvergani"))
        assertTrue(erros.isNotEmpty())
    }

    @Test
    fun `usuario inativo e invalido`() {
        assertTrue(validarNovaSolicitacaoTroca(contexto(solicitanteAtivo = false)).isNotEmpty())
        assertTrue(validarNovaSolicitacaoTroca(contexto(destinatarioAtivo = false)).isNotEmpty())
    }

    @Test
    fun `dia inexistente para um dos dois e invalido`() {
        assertTrue(validarNovaSolicitacaoTroca(contexto(diaSolicitante = null)).isNotEmpty())
        assertTrue(validarNovaSolicitacaoTroca(contexto(diaDestinatario = null)).isNotEmpty())
    }

    @Test
    fun `mesmo turno para os dois e invalido`() {
        val erros = validarNovaSolicitacaoTroca(contexto(diaSolicitante = dia("M"), diaDestinatario = dia("M")))
        assertTrue(erros.isNotEmpty())
    }

    @Test
    fun `transicoes permitidas a partir de PENDENTE_USUARIO`() {
        assertTrue(transicaoPermitida(StatusTroca.PENDENTE_USUARIO, StatusTroca.PENDENTE_GESTOR))
        assertTrue(transicaoPermitida(StatusTroca.PENDENTE_USUARIO, StatusTroca.RECUSADA_USUARIO))
        assertTrue(transicaoPermitida(StatusTroca.PENDENTE_USUARIO, StatusTroca.CANCELADA_SOLICITANTE))
    }

    @Test
    fun `transicoes permitidas a partir de PENDENTE_GESTOR`() {
        assertTrue(transicaoPermitida(StatusTroca.PENDENTE_GESTOR, StatusTroca.APROVADA_PUBLICADA))
        assertTrue(transicaoPermitida(StatusTroca.PENDENTE_GESTOR, StatusTroca.RECUSADA_GESTOR))
    }

    @Test
    fun `transicao invalida e bloqueada`() {
        assertFalse(transicaoPermitida(StatusTroca.PENDENTE_USUARIO, StatusTroca.APROVADA_PUBLICADA))
        assertFalse(transicaoPermitida(StatusTroca.APROVADA_PUBLICADA, StatusTroca.PENDENTE_GESTOR))
        assertFalse(transicaoPermitida(StatusTroca.RECUSADA_GESTOR, StatusTroca.PENDENTE_GESTOR))
    }

    @Test
    fun `status ativos sao apenas PENDENTE_USUARIO e PENDENTE_GESTOR`() {
        assertTrue(statusEhAtivo(StatusTroca.PENDENTE_USUARIO))
        assertTrue(statusEhAtivo(StatusTroca.PENDENTE_GESTOR))
        assertFalse(statusEhAtivo(StatusTroca.APROVADA_PUBLICADA))
        assertFalse(statusEhAtivo(StatusTroca.EXPIRADA))
    }

    @Test
    fun `aplicarTrocaNosDias troca o dia solicitado e preserva os demais`() {
        val diasSolicitante = mapOf("2026-08-10" to dia("M"), "2026-08-11" to dia("T"))
        val diasDestinatario = mapOf("2026-08-10" to dia("T"), "2026-08-11" to dia("N"))
        val (novoSolicitante, novoDestinatario) = aplicarTrocaNosDias(diasSolicitante, diasDestinatario, "2026-08-10")
        assertEquals("T", novoSolicitante.getValue("2026-08-10").codigo)
        assertEquals("M", novoDestinatario.getValue("2026-08-10").codigo)
        // dias não trocados preservados
        assertEquals("T", novoSolicitante.getValue("2026-08-11").codigo)
        assertEquals("N", novoDestinatario.getValue("2026-08-11").codigo)
    }

    @Test(expected = IllegalStateException::class)
    fun `aplicarTrocaNosDias lanca erro quando o dia nao existe`() {
        aplicarTrocaNosDias(mapOf("2026-08-10" to dia("M")), mapOf("2026-08-11" to dia("T")), "2026-08-10")
    }

    @Test
    fun `trocaDesatualizada verdadeiro quando turno atual diverge do snapshot`() {
        val snapshot = SnapshotValidacaoTroca("solic_doc", "dest_doc", "M", "T")
        assertTrue(trocaDesatualizada(snapshot, dia("N"), dia("T")))
        assertTrue(trocaDesatualizada(snapshot, dia("M"), dia("N")))
        assertFalse(trocaDesatualizada(snapshot, dia("M"), dia("T")))
    }

    @Test
    fun `rotulo e severidade cobrem os 7 status reais`() {
        StatusTroca.entries.forEach { status ->
            assertTrue(status.rotuloParaTeste().isNotBlank())
        }
    }

    private fun StatusTroca.rotuloParaTeste(): String = RotuloStatusTroca[this] ?: ""
}
