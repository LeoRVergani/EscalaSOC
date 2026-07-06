package br.com.leorvergani.escalasoc.data.demo

import android.content.Context
import org.apache.poi.xssf.usermodel.XSSFWorkbook
import java.io.File
import java.io.FileOutputStream
import java.time.LocalDate
import java.time.format.DateTimeFormatter

object DemoScaleWorkbookGenerator {
    fun generate(context: Context): File {
        val outputFile = File(context.filesDir, FileName)
        val startDate = LocalDate.now()
        val dates = (0 until DaysToGenerate).map { offset -> startDate.plusDays(offset.toLong()) }
        val assignments = demoAssignments()

        XSSFWorkbook().use { workbook ->
            val escalaSheet = workbook.createSheet("Escala")
            escalaSheet.createRow(0).createCell(0).setCellValue("Escala demo")
            escalaSheet.createRow(1).createCell(0).setCellValue("Dados fake - Modo demo")

            dates.forEachIndexed { offset, date ->
                val row = escalaSheet.createRow(offset + ScaleFirstRowIndex)
                val assignment = assignments.getValue(offset)
                row.createCell(0).setCellValue(date.format(DateFormatter))
                row.createCell(2).setCellValue(assignment.madrugada.toCellText())
                row.createCell(3).setCellValue(assignment.manha.toCellText())
                row.createCell(4).setCellValue(assignment.tarde.toCellText())
                row.createCell(5).setCellValue(assignment.noite.toCellText())
                row.createCell(6).setCellValue("")
            }

            val escalistasSheet = workbook.createSheet("Escalistas")
            escalistasSheet.createRow(0).createCell(0).setCellValue("Escalistas demo")
            escalistasSheet.createRow(1).createCell(0).setCellValue("Dados fake - Modo demo")
            val dateRow = escalistasSheet.createRow(2)
            dateRow.createCell(2).setCellValue("Colaborador")
            dates.forEachIndexed { offset, date ->
                dateRow.createCell(offset + EscalistasFirstDateColumn).setCellValue(date.format(DateFormatter))
            }

            DemoUser.entries.forEachIndexed { userIndex, user ->
                val row = escalistasSheet.createRow(userIndex + EscalistasFirstCollaboratorRowIndex)
                row.createCell(2).setCellValue(user.scaleName)
                dates.forEachIndexed { offset, _ ->
                    val worksOnDate = assignments.getValue(offset).workingUsers().contains(user)
                    row.createCell(offset + EscalistasFirstDateColumn).setCellValue(if (worksOnDate) "" else "DF")
                }
            }

            FileOutputStream(outputFile).use { output -> workbook.write(output) }
        }

        return outputFile
    }

    private fun demoAssignments(): Map<Int, DemoDayAssignment> {
        val soc1 = DemoUser.REQUESTER
        val soc2 = DemoUser.TARGET

        return mapOf(
            0 to DemoDayAssignment(manha = listOf(soc1)),
            // Offset +1: soc1 e soc2 trabalham no mesmo dia em turnos diferentes.
            1 to DemoDayAssignment(manha = listOf(soc1), tarde = listOf(soc2)),
            2 to DemoDayAssignment(tarde = listOf(soc2)),
            // Offset +3: soc1 trabalha na Noite.
            3 to DemoDayAssignment(noite = listOf(soc1)),
            // Offset +4: soc2 trabalha na Madrugada.
            4 to DemoDayAssignment(madrugada = listOf(soc2)),
            5 to DemoDayAssignment(),
            6 to DemoDayAssignment(manha = listOf(soc1), noite = listOf(soc2)),
            7 to DemoDayAssignment(tarde = listOf(soc1)),
            8 to DemoDayAssignment(madrugada = listOf(soc2)),
            9 to DemoDayAssignment(),
            10 to DemoDayAssignment(noite = listOf(soc1)),
            11 to DemoDayAssignment(manha = listOf(soc2)),
            12 to DemoDayAssignment(tarde = listOf(soc1)),
            13 to DemoDayAssignment(madrugada = listOf(soc2)),
            14 to DemoDayAssignment(),
            15 to DemoDayAssignment(manha = listOf(soc1), tarde = listOf(soc2)),
            16 to DemoDayAssignment(noite = listOf(soc2)),
            17 to DemoDayAssignment(madrugada = listOf(soc1)),
            18 to DemoDayAssignment(),
            19 to DemoDayAssignment(tarde = listOf(soc1)),
            20 to DemoDayAssignment(manha = listOf(soc2)),
            21 to DemoDayAssignment(noite = listOf(soc1), madrugada = listOf(soc2)),
            22 to DemoDayAssignment(),
            23 to DemoDayAssignment(manha = listOf(soc1)),
            24 to DemoDayAssignment(tarde = listOf(soc2)),
            25 to DemoDayAssignment(noite = listOf(soc1)),
            26 to DemoDayAssignment(madrugada = listOf(soc2)),
            27 to DemoDayAssignment(),
            28 to DemoDayAssignment(manha = listOf(soc1), noite = listOf(soc2)),
            29 to DemoDayAssignment(tarde = listOf(soc1))
        )
    }

    private fun List<DemoUser>.toCellText(): String = joinToString(" / ") { it.scaleName }

    private data class DemoDayAssignment(
        val madrugada: List<DemoUser> = emptyList(),
        val manha: List<DemoUser> = emptyList(),
        val tarde: List<DemoUser> = emptyList(),
        val noite: List<DemoUser> = emptyList()
    ) {
        fun workingUsers(): Set<DemoUser> = (madrugada + manha + tarde + noite).toSet()
    }

    private const val FileName = "escala-demo.xlsx"
    private const val DaysToGenerate = 30
    private const val ScaleFirstRowIndex = 2
    private const val EscalistasFirstDateColumn = 3
    private const val EscalistasFirstCollaboratorRowIndex = 3
    private val DateFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy")
}

