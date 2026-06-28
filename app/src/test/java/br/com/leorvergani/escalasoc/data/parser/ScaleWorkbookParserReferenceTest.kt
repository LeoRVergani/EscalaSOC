package br.com.leorvergani.escalasoc.data.parser

import br.com.leorvergani.escalasoc.domain.model.ShiftType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.time.LocalDate

class ScaleWorkbookParserReferenceTest {
    @Test
    fun parsesReferenceXlsForLvergani() {
        val file = File("../referencias/escala-real/Escala-SOC-Controle-Julho.xls")
        val result = ScaleWorkbookParser().parse(
            file = file,
            fileName = file.name,
            extension = "xls",
            selectedCollaborator = "lvergani"
        )

        assertTrue(result.errors.joinToString(), result.errors.isEmpty())
        assertTrue(result.hasEscalaSheet)
        assertTrue(result.hasEscalistasSheet)
        assertTrue(result.collaborators.contains("lvergani"))
        assertEquals("lvergani", result.selectedCollaborator)
        assertFalse(result.collaborators.contains("DIA/MÊS"))
        assertFalse(result.collaborators.contains("Dia Semana"))
        assertEquals(30, result.days.size)
        assertEquals(LocalDate.of(2026, 6, 26), result.periodStart)
        assertEquals(LocalDate.of(2026, 7, 25), result.periodEnd)
        assertEquals(ShiftType.FOLGA, result.days.first { it.date == LocalDate.of(2026, 6, 28) }.type)
        assertEquals(ShiftType.NOITE, result.days.first { it.date == LocalDate.of(2026, 6, 29) }.type)
        assertEquals(ShiftType.MANHA, result.days.first { it.date == LocalDate.of(2026, 6, 30) }.type)
        assertEquals(ShiftType.MANHA, result.days.first { it.date == LocalDate.of(2026, 7, 1) }.type)
        assertEquals(ShiftType.FOLGA, result.days.first { it.date == LocalDate.of(2026, 7, 5) }.type)
    }
}
