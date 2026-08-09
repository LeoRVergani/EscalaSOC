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
        endTime: String? = null
    ) = ShiftDay(date = LocalDate.of(2026, 8, 10), type = type, label = label, startTime = startTime, endTime = endTime)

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
}
