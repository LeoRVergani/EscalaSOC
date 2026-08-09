package br.com.leorvergani.escalasoc.domain.model

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Cobre [buildPeriodCalendarGrid]/[competenciaHeaderLabel] — grade e
 * cabeçalho do calendário pela competência operacional (26→25), nunca por
 * mês civil (FASE 7K-3F).
 */
class PeriodCalendarGridTest {

    // A) 26/07/2026 -> 25/08/2026: primeira/última data corretas, nenhuma fora do período, julho e agosto na mesma grade.
    @Test
    fun `competencia 26-07 a 25-08 produz grade unica com primeira e ultima data corretas`() {
        val start = LocalDate.of(2026, 7, 26)
        val end = LocalDate.of(2026, 8, 25)
        val grid = buildPeriodCalendarGrid(start, end)
        val validDates = grid.mapNotNull { it.date }

        assertEquals(start, validDates.first())
        assertEquals(end, validDates.last())
        assertEquals(31, validDates.size)
        assertTrue(validDates.any { it.month.value == 7 })
        assertTrue(validDates.any { it.month.value == 8 })
        assertTrue(validDates.none { it.isBefore(start) || it.isAfter(end) })
    }

    @Test
    fun `primeira linha da grade de 26-07 a 25-08 comeca em 26 no domingo`() {
        val grid = buildPeriodCalendarGrid(LocalDate.of(2026, 7, 26), LocalDate.of(2026, 8, 25))
        val firstRow = grid.take(7).map { it.date?.dayOfMonth }
        assertEquals(listOf(26, 27, 28, 29, 30, 31, 1), firstRow)
    }

    // E) células antes do início e depois do fim são null (desabilitadas) — última linha "23 24 25" + 4 preenchimentos.
    @Test
    fun `ultima linha completa a semana com celulas de preenchimento apos o fim do periodo`() {
        val grid = buildPeriodCalendarGrid(LocalDate.of(2026, 7, 26), LocalDate.of(2026, 8, 25))
        val lastRow = grid.takeLast(7)
        assertEquals(listOf(23, 24, 25), lastRow.take(3).map { it.date?.dayOfMonth })
        assertTrue(lastRow.drop(3).all { it.date == null })
    }

    // B) 26/12/2026 -> 25/01/2027: atravessa a virada de ano corretamente.
    @Test
    fun `competencia atravessando o ano novo produz datas corretas nos dois anos`() {
        val start = LocalDate.of(2026, 12, 26)
        val end = LocalDate.of(2027, 1, 25)
        val grid = buildPeriodCalendarGrid(start, end)
        val validDates = grid.mapNotNull { it.date }

        assertEquals(start, validDates.first())
        assertEquals(end, validDates.last())
        assertTrue(validDates.any { it.year == 2026 })
        assertTrue(validDates.any { it.year == 2027 })
    }

    // C) período iniciando num domingo -> nenhuma célula de preenchimento antes da primeira data.
    @Test
    fun `periodo iniciando no domingo nao tem preenchimento antes da primeira data`() {
        val start = LocalDate.of(2026, 7, 26) // domingo
        val grid = buildPeriodCalendarGrid(start, LocalDate.of(2026, 8, 25))
        assertEquals(start, grid.first().date)
    }

    // D) período iniciando no meio da semana -> preenchimento antes da primeira data, alinhado ao dia real da semana.
    @Test
    fun `periodo iniciando no meio da semana tem preenchimento alinhado ao dia real`() {
        val start = LocalDate.of(2026, 8, 26) // quarta-feira
        val grid = buildPeriodCalendarGrid(start, LocalDate.of(2026, 9, 25))
        val firstRow = grid.take(7)
        // quarta-feira é a 4ª coluna (índice 3): DOM SEG TER QUA -> 3 preenchimentos antes.
        assertNull(firstRow[0].date)
        assertNull(firstRow[1].date)
        assertNull(firstRow[2].date)
        assertEquals(start, firstRow[3].date)
    }

    @Test
    fun `fevereiro dentro do periodo e mantido intacto`() {
        val start = LocalDate.of(2026, 1, 26)
        val end = LocalDate.of(2026, 2, 25)
        val grid = buildPeriodCalendarGrid(start, end)
        val validDates = grid.mapNotNull { it.date }
        assertEquals(start, validDates.first())
        assertEquals(end, validDates.last())
        assertTrue(validDates.any { it.month.value == 2 && it.dayOfMonth == 25 })
    }

    @Test
    fun `periodo inteiro no mesmo mes nao gera cabecalho duplo`() {
        assertEquals("Agosto de 2026", competenciaHeaderLabel(LocalDate.of(2026, 8, 1), LocalDate.of(2026, 8, 15)))
    }

    // Cabeçalho: meses diferentes no mesmo ano.
    @Test
    fun `cabecalho combina os dois meses no mesmo ano sem duplicar o ano`() {
        val label = competenciaHeaderLabel(LocalDate.of(2026, 7, 26), LocalDate.of(2026, 8, 25))
        assertEquals("Julho — agosto de 2026", label)
    }

    // Cabeçalho: virada de ano mostra os dois anos.
    @Test
    fun `cabecalho mostra os dois anos quando atravessa a virada`() {
        val label = competenciaHeaderLabel(LocalDate.of(2026, 12, 26), LocalDate.of(2027, 1, 25))
        assertEquals("Dezembro de 2026 — janeiro de 2027", label)
    }
}
