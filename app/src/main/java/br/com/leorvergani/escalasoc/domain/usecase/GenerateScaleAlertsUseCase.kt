package br.com.leorvergani.escalasoc.domain.usecase

import br.com.leorvergani.escalasoc.data.parser.ScaleParseResult
import br.com.leorvergani.escalasoc.domain.model.ShiftAlert
import br.com.leorvergani.escalasoc.domain.model.ShiftDay
import br.com.leorvergani.escalasoc.domain.model.ShiftType
import java.time.Duration
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter

class GenerateScaleAlertsUseCase {
    private val AlertDateFormatter = DateTimeFormatter.ofPattern("dd/MM")

    operator fun invoke(result: ScaleParseResult): List<ShiftAlert> {
        val alerts = mutableListOf<ShiftAlert>()
        val days = result.days.sortedBy { it.date }
        if (days.isEmpty()) return emptyList()

        alerts += ShiftAlert(
            title = "Fonte da escala",
            message = "${result.fileName} • ${result.periodStart} a ${result.periodEnd} • ${result.selectedCollaborator.orEmpty()}",
            severity = ShiftAlert.Severity.INFO,
            date = result.periodStart
        )

        generateRestAlerts(days, alerts)
        generateSixByOneAlerts(days, alerts)
        days.filter { it.type == ShiftType.INCONSISTENCIA }.forEach { day ->
            alerts += ShiftAlert(
                title = "Inconsistência na escala",
                message = "${day.date}: ${day.label}. ${day.notes.orEmpty()}",
                severity = ShiftAlert.Severity.ATENCAO,
                date = day.date
            )
        }
        if (alerts.none { it.title.contains("6x1") && it.severity == ShiftAlert.Severity.CRITICO }) {
            alerts += ShiftAlert(
                title = "Regra 6x1 dentro do limite",
                message = "Nenhuma sequência acima de 6 dias trabalhados foi encontrada.",
                severity = ShiftAlert.Severity.INFO,
                date = result.periodStart
            )
        }
        return alerts
    }

    private fun generateRestAlerts(days: List<ShiftDay>, alerts: MutableList<ShiftAlert>) {
        val workDays = days.filter { it.type.isWorkedForAlerts() }
        workDays.zipWithNext().forEach { (previous, next) ->
            val rest = Duration.between(previous.endDateTime(), next.startDateTime()).toHours()
            if (rest < 11) {
                alerts += ShiftAlert(
                    title = "Descanso menor que 11h",
                    message = "${previous.date.format(AlertDateFormatter)} ${previous.type.label} → ${next.date.format(AlertDateFormatter)} ${next.type.label}: ${rest}h de descanso.",
                    severity = ShiftAlert.Severity.CRITICO,
                    date = next.date
                )
            }
        }
    }

    private fun generateSixByOneAlerts(days: List<ShiftDay>, alerts: MutableList<ShiftAlert>) {
        var sequence = 0
        var start = days.first().date
        days.forEach { day ->
            if (day.type.isWorkedForAlerts()) {
                if (sequence == 0) start = day.date
                sequence += 1
                if (sequence > 6) {
                    alerts += ShiftAlert(
                        title = "Regra 6x1 excedida",
                        message = "Sequência de $sequence dias trabalhados desde $start.",
                        severity = ShiftAlert.Severity.CRITICO,
                        date = day.date
                    )
                }
            } else {
                sequence = 0
            }
        }
    }

    private fun ShiftType.isWorkedForAlerts(): Boolean = when (this) {
        ShiftType.MANHA, ShiftType.TARDE, ShiftType.NOITE, ShiftType.MADRUGADA, ShiftType.HORA_EXTRA -> true
        else -> false
    }

    private fun ShiftDay.startDateTime(): LocalDateTime = LocalDateTime.of(date, LocalTime.parse(startTime ?: "00:00"))

    private fun ShiftDay.endDateTime(): LocalDateTime {
        val base = LocalDateTime.of(date, LocalTime.parse(endTime ?: "00:00"))
        return if (crossesMidnight) base.plusDays(1) else base
    }
}
