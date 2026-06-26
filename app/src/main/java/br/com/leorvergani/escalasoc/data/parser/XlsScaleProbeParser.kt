package br.com.leorvergani.escalasoc.data.parser

import org.apache.poi.hssf.usermodel.HSSFWorkbook
import org.apache.poi.xssf.usermodel.XSSFWorkbook
import java.io.File
import java.io.FileInputStream

class XlsScaleProbeParser {
    fun probe(file: File, extension: String): ScaleProbeResult {
        return try {
            FileInputStream(file).use { input ->
                val sheetNames = when (extension) {
                    "xls" -> HSSFWorkbook(input).use { workbook ->
                        List(workbook.numberOfSheets) { index -> workbook.getSheetName(index) }
                    }
                    "xlsx" -> XSSFWorkbook(input).use { workbook ->
                        List(workbook.numberOfSheets) { index -> workbook.getSheetName(index) }
                    }
                    else -> return ScaleProbeResult.Failure("Formato inválido. Use um arquivo .xls ou .xlsx.")
                }

                ScaleProbeResult.Success(
                    sheetNames = sheetNames,
                    hasEscalistasSheet = sheetNames.any { it.equals("Escalistas", ignoreCase = true) },
                    hasEscalaSheet = sheetNames.any { it.equals("Escala", ignoreCase = true) }
                )
            }
        } catch (_: Throwable) {
            ScaleProbeResult.Failure("Não foi possível abrir a planilha. Verifique se o arquivo não está corrompido ou protegido.")
        }
    }
}

sealed interface ScaleProbeResult {
    data class Success(
        val sheetNames: List<String>,
        val hasEscalistasSheet: Boolean,
        val hasEscalaSheet: Boolean
    ) : ScaleProbeResult

    data class Failure(val message: String) : ScaleProbeResult
}
