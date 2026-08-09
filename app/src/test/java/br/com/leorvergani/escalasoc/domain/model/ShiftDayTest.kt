package br.com.leorvergani.escalasoc.domain.model

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ShiftDayTest {
    private fun day(
        type: ShiftType = ShiftType.MANHA,
        label: String = type.label,
        startTime: String? = null,
        endTime: String? = null,
        sourceCode: String? = null
    ) = ShiftDay(date = LocalDate.of(2026, 8, 10), type = type, label = label, startTime = startTime, endTime = endTime, sourceCode = sourceCode)

    @Test
    fun `codeAndLabel combina codigo e descricao quando diferentes`() {
        val dia = day(type = ShiftType.MANHA, label = "Manhã")
        assertEquals("M · Manhã", dia.codeAndLabel)
    }

    @Test
    fun `codeAndLabel usa so o codigo quando catalogo nao resolveu descricao (fallback seguro)`() {
        val dia = day(type = ShiftType.FOLGA, label = ShiftType.FOLGA.code)
        assertEquals(ShiftType.FOLGA.code, dia.codeAndLabel)
    }

    @Test
    fun `hasTimeRange verdadeiro so quando ha inicio e fim reais`() {
        assertTrue(day(startTime = "07:00", endTime = "13:00").hasTimeRange)
        assertFalse(day(startTime = null, endTime = null).hasTimeRange)
    }

    // I) M -> "M · Manhã" usando o código real do Firebase (sourceCode), não o ShiftType legado.
    @Test
    fun `I - codeAndLabel usa sourceCode real do Firebase quando disponivel`() {
        val dia = day(type = ShiftType.MANHA, label = "Manhã", sourceCode = "M")
        assertEquals("M · Manhã", dia.codeAndLabel)
    }

    // I) DF -> "DF · DSR - Final de Semana" (não "F", que é o código interno de ShiftType.FOLGA).
    @Test
    fun `I - codeAndLabel de DF usa o codigo real DF, nao o ShiftType FOLGA legado`() {
        val dia = day(type = ShiftType.FOLGA, label = "DSR - Final de Semana", sourceCode = "DF")
        assertEquals("DF · DSR - Final de Semana", dia.codeAndLabel)
    }

    // J) Regressão direta do bug real reportado em teste físico: nunca produzir "F · DF".
    @Test
    fun `J - nunca produz F pontocentral DF`() {
        val dia = day(type = ShiftType.FOLGA, label = "DF", sourceCode = "DF")
        assertFalse(dia.codeAndLabel.startsWith("F ·"))
        assertEquals("DF", dia.codeAndLabel)
    }

    @Test
    fun `sem sourceCode cai para o codigo interno do ShiftType (escalas locais-XLS, comportamento inalterado)`() {
        val dia = day(type = ShiftType.FOLGA, label = "Folga", sourceCode = null)
        assertEquals("F · Folga", dia.codeAndLabel)
    }
}
