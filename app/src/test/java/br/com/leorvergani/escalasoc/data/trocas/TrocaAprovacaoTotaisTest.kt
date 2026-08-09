package br.com.leorvergani.escalasoc.data.trocas

import br.com.leorvergani.escalasoc.data.escalaici.DiaEscalaIci
import br.com.leorvergani.escalasoc.data.escalaici.TipoTurnoEscalaIci
import br.com.leorvergani.escalasoc.data.escalaici.Totais
import br.com.leorvergani.escalasoc.data.escalaici.calcularTotais
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Cobre exatamente os itens A-G pedidos na revisão 7K-3E-R1: os dois dias são
 * trocados, os demais dias são preservados, os totais dos DOIS colaboradores
 * são recalculados (nunca deixados com valor antigo) e a mudança
 * trabalho↔folga aparece nos contadores certos — mesma composição
 * (`aplicarTrocaNosDias` + `calcularTotais`) usada dentro da transação de
 * `TrocasEscalaRepository.gestorAprovarEPublicar`.
 */
class TrocaAprovacaoTotaisTest {
    private val catalogo = mapOf(
        "M" to TipoTurnoEscalaIci("M", "Manhã", "TRABALHO", "07:00", "13:00", 360, false, false),
        "T" to TipoTurnoEscalaIci("T", "Tarde", "TRABALHO", "13:00", "19:00", 360, false, false),
        "DF" to TipoTurnoEscalaIci("DF", "Descanso", "DESCANSO", null, null, 0, false, false)
    )

    private val diaTrocado = "2026-08-10"

    private val diasSolicitanteAntes = mapOf(
        diaTrocado to DiaEscalaIci("M", "07:00", "13:00", 360, false),
        "2026-08-11" to DiaEscalaIci("T", "13:00", "19:00", 360, false)
    )
    private val diasDestinatarioAntes = mapOf(
        diaTrocado to DiaEscalaIci("DF", null, null, null, null),
        "2026-08-11" to DiaEscalaIci("T", "13:00", "19:00", 360, false)
    )

    @Test
    fun `A - os dois dias sao trocados`() {
        val (novoSolicitante, novoDestinatario) = aplicarTrocaNosDias(diasSolicitanteAntes, diasDestinatarioAntes, diaTrocado)
        assertEquals("DF", novoSolicitante.getValue(diaTrocado).codigo)
        assertEquals("M", novoDestinatario.getValue(diaTrocado).codigo)
    }

    @Test
    fun `B - os demais dias permanecem iguais`() {
        val (novoSolicitante, novoDestinatario) = aplicarTrocaNosDias(diasSolicitanteAntes, diasDestinatarioAntes, diaTrocado)
        assertEquals("T", novoSolicitante.getValue("2026-08-11").codigo)
        assertEquals("T", novoDestinatario.getValue("2026-08-11").codigo)
    }

    @Test
    fun `C - totais do solicitante sao recalculados apos a troca`() {
        val (novoSolicitante, _) = aplicarTrocaNosDias(diasSolicitanteAntes, diasDestinatarioAntes, diaTrocado)
        val totaisAntes = calcularTotais(diasSolicitanteAntes, catalogo)
        val totaisDepois = calcularTotais(novoSolicitante, catalogo)

        assertEquals(Totais(min = 720, diasTrabalhados = 2, df = 0), totaisAntes)
        assertEquals(Totais(min = 360, diasTrabalhados = 1, df = 1), totaisDepois)
    }

    @Test
    fun `D - totais do destinatario sao recalculados apos a troca`() {
        val (_, novoDestinatario) = aplicarTrocaNosDias(diasSolicitanteAntes, diasDestinatarioAntes, diaTrocado)
        val totaisAntes = calcularTotais(diasDestinatarioAntes, catalogo)
        val totaisDepois = calcularTotais(novoDestinatario, catalogo)

        assertEquals(Totais(min = 360, diasTrabalhados = 1, df = 1), totaisAntes)
        assertEquals(Totais(min = 720, diasTrabalhados = 2, df = 0), totaisDepois)
    }

    @Test
    fun `E - totais nao permanecem com os valores anteriores`() {
        val (novoSolicitante, novoDestinatario) = aplicarTrocaNosDias(diasSolicitanteAntes, diasDestinatarioAntes, diaTrocado)
        assertNotEquals(calcularTotais(diasSolicitanteAntes, catalogo), calcularTotais(novoSolicitante, catalogo))
        assertNotEquals(calcularTotais(diasDestinatarioAntes, catalogo), calcularTotais(novoDestinatario, catalogo))
    }

    @Test
    fun `F - mudanca trabalho-folga reflete em diasTrabalhados, df e min`() {
        val (novoSolicitante, novoDestinatario) = aplicarTrocaNosDias(diasSolicitanteAntes, diasDestinatarioAntes, diaTrocado)
        val totaisSolicitanteDepois = calcularTotais(novoSolicitante, catalogo)
        val totaisDestinatarioDepois = calcularTotais(novoDestinatario, catalogo)

        // Solicitante foi de M (trabalho) para DF (descanso) no dia trocado.
        assertEquals(1, totaisSolicitanteDepois.diasTrabalhados)
        assertEquals(1, totaisSolicitanteDepois.df)
        assertEquals(360, totaisSolicitanteDepois.min)

        // Destinatário foi de DF (descanso) para M (trabalho) no dia trocado.
        assertEquals(2, totaisDestinatarioDepois.diasTrabalhados)
        assertEquals(0, totaisDestinatarioDepois.df)
        assertEquals(720, totaisDestinatarioDepois.min)
    }

    /**
     * G - a aprovação só pode seguir para APROVADA_PUBLICADA depois de duas
     * validações bem-sucedidas: (1) a transição de status é permitida a
     * partir do estado atual e (2) a escala não mudou desde a criação do
     * snapshot. `TrocasEscalaRepository.gestorAprovarEPublicar` só recalcula
     * `totais`/aplica a troca DEPOIS de checar as duas dentro da mesma
     * transação — aqui provamos que as funções puras que a transação usa
     * para decidir isso realmente bloqueiam quando alguma delas falha (o
     * lado Firestore em si só é observável com Emulator, fora do escopo de
     * um teste de unidade).
     */
    @Test
    fun `G - transicao para APROVADA_PUBLICADA exige PENDENTE_GESTOR e snapshot atualizado`() {
        assertTrue(transicaoPermitida(StatusTroca.PENDENTE_GESTOR, StatusTroca.APROVADA_PUBLICADA))
        assertEquals(false, transicaoPermitida(StatusTroca.PENDENTE_USUARIO, StatusTroca.APROVADA_PUBLICADA))

        val snapshot = SnapshotValidacaoTroca("solic_doc", "dest_doc", "M", "DF")
        assertEquals(false, trocaDesatualizada(snapshot, diasSolicitanteAntes[diaTrocado], diasDestinatarioAntes[diaTrocado]))
        val diaSolicitanteMudou = DiaEscalaIci("T", "13:00", "19:00", 360, false)
        assertTrue(trocaDesatualizada(snapshot, diaSolicitanteMudou, diasDestinatarioAntes[diaTrocado]))
    }
}
