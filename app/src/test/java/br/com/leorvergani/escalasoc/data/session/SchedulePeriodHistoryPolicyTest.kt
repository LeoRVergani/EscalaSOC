package br.com.leorvergani.escalasoc.data.session

import br.com.leorvergani.escalasoc.data.parser.ScaleParseResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class SchedulePeriodHistoryPolicyTest {
    private fun scale(start: LocalDate, end: LocalDate, tag: String = "$start-$end"): ScaleParseResult {
        return ScaleParseResult(
            fileName = tag,
            periodStart = start,
            periodEnd = end,
            sheetNames = emptyList(),
            collaborators = emptyList(),
            selectedCollaborator = "lvergani",
            days = emptyList(),
            warnings = emptyList(),
            errors = emptyList(),
            hasEscalaSheet = true,
            hasEscalistasSheet = true
        )
    }

    private val junho = scale(LocalDate.of(2026, 6, 26), LocalDate.of(2026, 7, 25))
    private val julho = scale(LocalDate.of(2026, 7, 26), LocalDate.of(2026, 8, 25))
    private val agosto = scale(LocalDate.of(2026, 8, 26), LocalDate.of(2026, 9, 25))

    @Test
    fun `mantem periodo anterior e atual apos segunda importacao`() {
        val history = SchedulePeriodHistoryPolicy.withIncoming(listOf(junho), julho)
        assertEquals(setOf(junho, julho), history.toSet())
        assertEquals(2, history.size)
    }

    @Test
    fun `dia 25 seleciona o periodo anterior`() {
        val history = listOf(junho, julho)
        val selected = SchedulePeriodHistoryPolicy.select(history, LocalDate.of(2026, 7, 25))
        assertEquals(junho, selected)
    }

    @Test
    fun `dia 26 seleciona o periodo novo`() {
        val history = listOf(junho, julho)
        val selected = SchedulePeriodHistoryPolicy.select(history, LocalDate.of(2026, 7, 26))
        assertEquals(julho, selected)
    }

    @Test
    fun `versao repetida do mesmo periodo e deduplicada mantendo a mais recente`() {
        val julhoReprocessado = scale(julho.periodStart!!, julho.periodEnd!!, tag = "reprocessado")
        val history = SchedulePeriodHistoryPolicy.withIncoming(listOf(junho, julho), julhoReprocessado)
        assertEquals(2, history.size)
        assertEquals(julhoReprocessado, history.first { it.isSamePeriodAs(julho) })
    }

    @Test
    fun `terceiro periodo descarta somente o mais antigo`() {
        val history = SchedulePeriodHistoryPolicy.withIncoming(listOf(junho, julho), agosto)
        assertEquals(setOf(julho, agosto), history.toSet())
        assertEquals(2, history.size)
    }

    @Test
    fun `escala firebase antiga nao apaga a escala local mais nova`() {
        // A local (julho) já está sozinha no histórico; chega um cache Firebase
        // antigo (junho) depois dela — junho não pode substituir julho, só
        // conviver como período anterior.
        val history = SchedulePeriodHistoryPolicy.withIncoming(listOf(julho), junho)
        assertEquals(setOf(junho, julho), history.toSet())
        val selectedHoje = SchedulePeriodHistoryPolicy.select(history, LocalDate.of(2026, 7, 26))
        assertEquals(julho, selectedHoje)
    }

    @Test
    fun `firebase atual pode ser selecionado normalmente`() {
        val history = SchedulePeriodHistoryPolicy.withIncoming(listOf(junho), julho)
        val selected = SchedulePeriodHistoryPolicy.select(history, LocalDate.of(2026, 8, 1))
        assertEquals(julho, selected)
    }

    @Test
    fun `sem periodo contendo a data seleciona o futuro mais proximo`() {
        val history = listOf(julho, agosto)
        val selected = SchedulePeriodHistoryPolicy.select(history, LocalDate.of(2026, 7, 1))
        assertEquals(julho, selected)
    }

    @Test
    fun `sem periodo futuro seleciona o mais recente`() {
        val history = listOf(junho, julho)
        val selected = SchedulePeriodHistoryPolicy.select(history, LocalDate.of(2026, 12, 1))
        assertEquals(julho, selected)
    }

    @Test
    fun `historico vazio nao seleciona nada`() {
        assertNull(SchedulePeriodHistoryPolicy.select(emptyList(), LocalDate.of(2026, 7, 26)))
    }

    @Test
    fun `periodo sem datas validas e ignorado ao entrar no historico`() {
        val invalido = scale(LocalDate.of(2026, 7, 26), LocalDate.of(2026, 8, 25)).copy(periodEnd = null)
        val history = SchedulePeriodHistoryPolicy.withIncoming(listOf(junho), invalido)
        assertEquals(listOf(junho), history)
    }

    private fun ScaleParseResult.isSamePeriodAs(other: ScaleParseResult): Boolean =
        periodStart == other.periodStart && periodEnd == other.periodEnd
}
