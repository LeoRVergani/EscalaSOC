package br.com.leorvergani.escalasoc.data.parser

import br.com.leorvergani.escalasoc.domain.model.ShiftType
import org.apache.poi.hssf.usermodel.HSSFWorkbook
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.io.FileOutputStream
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/**
 * FASE 7k-3: o período oficial começa no dia 26 e termina no dia 25 do mês
 * seguinte, com duração variável (28 a 31 dias) conforme os meses envolvidos.
 * Estes testes cobrem tamanhos de período que o arquivo real de referência
 * (30 dias, ver [ScaleWorkbookParserReferenceTest]) não exercita, incluindo o
 * último dia do período dependendo só da aba Escalistas (sem turno na aba
 * Escala) — o mesmo ponto onde o limite fixo de 30 linhas/colunas cortava a
 * leitura antes da correção.
 */
class ScaleWorkbookParserVariablePeriodTest {
    private val collaborator = "lvergani"

    @Test
    fun `periodo de 31 dias jul-ago 2026 e processado por completo`() {
        assertPeriodProcessedInFull(
            start = LocalDate.of(2026, 7, 26),
            expectedDays = 31,
            expectedEnd = LocalDate.of(2026, 8, 25)
        )
    }

    @Test
    fun `periodo de fevereiro em ano comum e processado por completo`() {
        assertPeriodProcessedInFull(
            start = LocalDate.of(2026, 2, 26),
            expectedDays = 28,
            expectedEnd = LocalDate.of(2026, 3, 25)
        )
    }

    @Test
    fun `periodo de fevereiro em ano bissexto e processado por completo`() {
        assertPeriodProcessedInFull(
            start = LocalDate.of(2028, 2, 26),
            expectedDays = 29,
            expectedEnd = LocalDate.of(2028, 3, 25)
        )
    }

    private fun assertPeriodProcessedInFull(start: LocalDate, expectedDays: Int, expectedEnd: LocalDate) {
        val file = buildScaleWorkbook(start = start, totalDays = expectedDays, collaborator = collaborator)
        try {
            val result = ScaleWorkbookParser().parse(
                file = file,
                fileName = file.name,
                extension = "xls",
                selectedCollaborator = collaborator
            )

            assertTrue(result.errors.joinToString(), result.errors.isEmpty())
            assertEquals(expectedDays, result.days.size)
            assertEquals(start, result.periodStart)
            assertEquals(expectedEnd, result.periodEnd)
            assertEquals(ShiftType.MANHA, result.days.first { it.date == start }.type)
            // Último dia do período: sem turno na aba Escala, status "DF" só na
            // aba Escalistas — só é lido corretamente se o limite de colunas
            // também acompanhar o tamanho real do período (não ficar fixo em 30).
            assertEquals(ShiftType.FOLGA, result.days.first { it.date == expectedEnd }.type)
        } finally {
            file.delete()
        }
    }

    private fun buildScaleWorkbook(start: LocalDate, totalDays: Int, collaborator: String): File {
        val dateFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy")
        val dates = (0 until totalDays).map { offset -> start.plusDays(offset.toLong()) }
        val outputFile = File.createTempFile("escala-periodo-variavel", ".xls")

        HSSFWorkbook().use { workbook ->
            val escalaSheet = workbook.createSheet("Escala")
            escalaSheet.createRow(0).createCell(0).setCellValue("Escala")
            escalaSheet.createRow(1).createCell(0).setCellValue("Teste")
            dates.forEachIndexed { offset, date ->
                val row = escalaSheet.createRow(offset + 2)
                row.createCell(0).setCellValue(date.format(dateFormatter))
                // Último dia do período propositalmente sem turno na aba Escala:
                // a classificação precisa vir do status na aba Escalistas.
                if (offset < dates.lastIndex) {
                    row.createCell(3).setCellValue(collaborator)
                }
            }

            val escalistasSheet = workbook.createSheet("Escalistas")
            escalistasSheet.createRow(0).createCell(0).setCellValue("Escalistas")
            escalistasSheet.createRow(1).createCell(0).setCellValue("Teste")
            val dateRow = escalistasSheet.createRow(2)
            dateRow.createCell(2).setCellValue("Colaborador")
            dates.forEachIndexed { offset, date ->
                dateRow.createCell(offset + 3).setCellValue(date.format(dateFormatter))
            }
            val collaboratorRow = escalistasSheet.createRow(3)
            collaboratorRow.createCell(2).setCellValue(collaborator)
            dates.forEachIndexed { offset, _ ->
                val status = if (offset == dates.lastIndex) "DF" else ""
                collaboratorRow.createCell(offset + 3).setCellValue(status)
            }

            FileOutputStream(outputFile).use { output -> workbook.write(output) }
        }

        return outputFile
    }
}
