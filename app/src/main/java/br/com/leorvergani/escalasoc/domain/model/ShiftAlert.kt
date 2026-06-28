package br.com.leorvergani.escalasoc.domain.model

import java.time.LocalDate

data class ShiftAlert(
    val title: String,
    val message: String,
    val severity: Severity,
    val date: LocalDate? = null
) {
    enum class Severity(val label: String) {
        INFO("Info"),
        ATENCAO("Atenção"),
        CRITICO("Crítico")
    }
}
