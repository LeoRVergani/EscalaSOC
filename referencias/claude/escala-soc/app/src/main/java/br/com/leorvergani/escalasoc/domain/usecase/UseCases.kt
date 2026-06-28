package br.com.leorvergani.escalasoc.domain.usecase

import br.com.leorvergani.escalasoc.domain.model.*
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.temporal.ChronoUnit
import javax.inject.Inject

// ─────────────────────────────────────────────────────────────
//  1. Próximo plantão (trabalho real)
// ─────────────────────────────────────────────────────────────
class FindNextShiftUseCase @Inject constructor() {

    /**
     * Retorna o próximo ShiftDay com turno de trabalho real
     * a partir de [from] (padrão: hoje).
     */
    operator fun invoke(
        days: List<ShiftDay>,
        from: LocalDate = LocalDate.now()
    ): ShiftDay? = days
        .filter { it.date >= from && it.type.isWorkShift }
        .minByOrNull { it.date }
}

// ─────────────────────────────────────────────────────────────
//  2. Próxima folga
// ─────────────────────────────────────────────────────────────
class FindNextDayOffUseCase @Inject constructor() {

    operator fun invoke(
        days: List<ShiftDay>,
        from: LocalDate = LocalDate.now()
    ): ShiftDay? = days
        .filter { it.date >= from && it.type == ShiftType.FOLGA }
        .minByOrNull { it.date }
}

// ─────────────────────────────────────────────────────────────
//  3. Validação: descanso mínimo de 11 horas
// ─────────────────────────────────────────────────────────────
class ValidateRestRuleUseCase @Inject constructor() {

    data class RestViolation(
        val day1: ShiftDay,
        val day2: ShiftDay,
        val actualRestMinutes: Long
    )

    operator fun invoke(days: List<ShiftDay>): List<RestViolation> {
        val workDays = days
            .filter { it.type.isWorkShift && it.startTime != null && it.endTime != null }
            .sortedBy { it.date }

        val violations = mutableListOf<RestViolation>()

        for (i in 0 until workDays.size - 1) {
            val current = workDays[i]
            val next    = workDays[i + 1]

            // Calcula fim do turno atual como DateTime
            val currentEnd = currentEndDateTime(current) ?: continue
            // Início do próximo turno
            val nextStart  = LocalDateTime.of(next.date, next.startTime!!)

            val restMinutes = ChronoUnit.MINUTES.between(currentEnd, nextStart)

            if (restMinutes in 0..(11 * 60 - 1)) {   // menos de 11h e não negativo
                violations += RestViolation(current, next, restMinutes)
            }
        }
        return violations
    }

    private fun currentEndDateTime(day: ShiftDay): LocalDateTime? {
        val endTime = day.endTime ?: return null
        // Se o turno cruza a meia-noite, o fim é no dia seguinte
        val endDate = if (day.crossesMidnight) day.date.plusDays(1) else day.date
        return LocalDateTime.of(endDate, endTime)
    }
}

// ─────────────────────────────────────────────────────────────
//  4. Validação: Regra 6x1 (máximo 6 dias seguidos)
// ─────────────────────────────────────────────────────────────
class ValidateSixOneRuleUseCase @Inject constructor() {

    data class SixOneViolation(
        val days: List<ShiftDay>,   // sequência violadora
        val consecutiveCount: Int
    )

    operator fun invoke(days: List<ShiftDay>): List<SixOneViolation> {
        val sorted = days.sortedBy { it.date }
        val violations = mutableListOf<SixOneViolation>()

        var streak = mutableListOf<ShiftDay>()

        sorted.forEach { day ->
            if (day.type.isWorkShift) {
                // Verifica se é consecutivo ao último
                val lastDate = streak.lastOrNull()?.date
                if (lastDate == null || day.date == lastDate.plusDays(1)) {
                    streak.add(day)
                } else {
                    checkStreak(streak, violations)
                    streak = mutableListOf(day)
                }
            } else {
                checkStreak(streak, violations)
                streak = mutableListOf()
            }
        }
        checkStreak(streak, violations)
        return violations
    }

    private fun checkStreak(
        streak: List<ShiftDay>,
        violations: MutableList<SixOneViolation>
    ) {
        if (streak.size > 6) {
            violations += SixOneViolation(streak.toList(), streak.size)
        }
    }
}

// ─────────────────────────────────────────────────────────────
//  5. Comparação de alterações entre escalas
// ─────────────────────────────────────────────────────────────
class CompareScaleChangesUseCase @Inject constructor() {

    data class ScaleChange(
        val date: LocalDate,
        val oldType: ShiftType,
        val newType: ShiftType,
        val description: String
    )

    /**
     * Compara a [oldSchedule] com a [newSchedule].
     * Retorna uma lista de mudanças encontradas.
     */
    operator fun invoke(
        oldSchedule: List<ShiftDay>,
        newSchedule: List<ShiftDay>
    ): List<ScaleChange> {
        val oldMap = oldSchedule.associateBy { it.date }
        val changes = mutableListOf<ScaleChange>()

        newSchedule.forEach { newDay ->
            val oldDay = oldMap[newDay.date]
            if (oldDay != null && oldDay.type != newDay.type) {
                changes += ScaleChange(
                    date        = newDay.date,
                    oldType     = oldDay.type,
                    newType     = newDay.type,
                    description = "Dia ${newDay.date}: ${oldDay.type.label} → ${newDay.type.label}"
                )
            }
        }
        return changes
    }
}

// ─────────────────────────────────────────────────────────────
//  6. Construtor de alertas: consolida todos os alertas gerados
//     pelos use cases acima em ShiftAlerts de domínio
// ─────────────────────────────────────────────────────────────
class BuildAlertsUseCase @Inject constructor(
    private val validateRest: ValidateRestRuleUseCase,
    private val validateSixOne: ValidateSixOneRuleUseCase
) {

    operator fun invoke(days: List<ShiftDay>): List<ShiftAlert> {
        val alerts = mutableListOf<ShiftAlert>()

        // Alertas de descanso insuficiente
        validateRest(days).forEach { v ->
            val hours = v.actualRestMinutes / 60
            val mins  = v.actualRestMinutes % 60
            alerts += ShiftAlert(
                id       = "rest_${v.day2.date}",
                date     = v.day2.date,
                severity = AlertSeverity.ATENCAO,
                title    = "Descanso menor que 11h",
                message  = "Entre ${v.day1.type.label} (${v.day1.date}) e " +
                           "${v.day2.type.label} (${v.day2.date}): " +
                           "${hours}h${if (mins > 0) "${mins}min" else ""} de descanso"
            )
        }

        // Alertas de regra 6x1
        validateSixOne(days).forEach { v ->
            alerts += ShiftAlert(
                id       = "sixone_${v.days.first().date}",
                date     = v.days.first().date,
                severity = AlertSeverity.ATENCAO,
                title    = "Regra 6x1 violada",
                message  = "${v.consecutiveCount} dias seguidos trabalhados " +
                           "(${v.days.first().date} → ${v.days.last().date})"
            )
        }

        // Alertas embarcados nos ShiftDays (vindos do JSON ou do banco)
        days.forEach { day ->
            day.alerts.forEach { embedded ->
                if (alerts.none { it.id == embedded.id }) {
                    alerts += embedded
                }
            }
        }

        return alerts.sortedWith(
            compareByDescending<ShiftAlert> { it.severity.priority }
                .thenBy { it.date }
        )
    }
}
