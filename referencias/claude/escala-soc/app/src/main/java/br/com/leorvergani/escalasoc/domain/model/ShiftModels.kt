package br.com.leorvergani.escalasoc.domain.model

import java.time.LocalDate
import java.time.LocalTime

// ─────────────────────────────────────────────────────────────
//  Enum de tipos de turno
// ─────────────────────────────────────────────────────────────
enum class ShiftType(
    val label: String,
    val startHour: Int?,  // hora de início padrão (null = sem turno)
    val endHour: Int?     // hora de fim padrão
) {
    MANHA    ("Manhã",      7,  13),
    TARDE    ("Tarde",     13,  19),
    NOITE    ("Noite",     19,   1),  // vai ao dia seguinte
    MADRUGADA("Madrugada",  1,   7),
    FOLGA    ("Folga",    null, null),
    FERIAS   ("Férias",   null, null),
    BH       ("BH",       null, null),
    ANIVERSARIO("Aniversário", null, null),
    HORA_EXTRA ("Hora Extra",   null, null),
    AFASTAMENTO("Afastamento",  null, null),
    INDEFINIDO ("Indefinido",   null, null);

    /** True se este turno representa um dia trabalhado */
    val isWorkShift: Boolean
        get() = this in setOf(MANHA, TARDE, NOITE, MADRUGADA, HORA_EXTRA)

    /** True se o turno cruza a meia-noite */
    val crossesMidnight: Boolean
        get() = this == NOITE || this == MADRUGADA
}

// ─────────────────────────────────────────────────────────────
//  Severidade de alerta
// ─────────────────────────────────────────────────────────────
enum class AlertSeverity(val label: String, val priority: Int) {
    INFO     ("Informação", 0),
    ATENCAO  ("Atenção",    1),
    CRITICO  ("Crítico",    2)
}

// ─────────────────────────────────────────────────────────────
//  Alerta de escala
// ─────────────────────────────────────────────────────────────
data class ShiftAlert(
    val id: String,
    val date: LocalDate,
    val severity: AlertSeverity,
    val title: String,
    val message: String
)

// ─────────────────────────────────────────────────────────────
//  Dia de escala (modelo de domínio — imutável)
// ─────────────────────────────────────────────────────────────
data class ShiftDay(
    val date: LocalDate,
    val type: ShiftType,
    val startTime: LocalTime?,
    val endTime: LocalTime?,
    val crossesMidnight: Boolean = type.crossesMidnight,
    val alerts: List<ShiftAlert> = emptyList(),
    val observacao: String? = null
) {
    /** Descrição resumida do horário: "07:00 → 13:00" */
    val horarioLabel: String
        get() = if (startTime != null && endTime != null) {
            "${startTime.toHHmm()} → ${endTime.toHHmm()}" +
                    if (crossesMidnight) " (+1)" else ""
        } else type.label

    /** True se há alertas críticos neste dia */
    val hasCriticalAlerts: Boolean
        get() = alerts.any { it.severity == AlertSeverity.CRITICO }
}

// ─────────────────────────────────────────────────────────────
//  Extensão auxiliar
// ─────────────────────────────────────────────────────────────
private fun LocalTime.toHHmm(): String =
    "%02d:%02d".format(hour, minute)

// ─────────────────────────────────────────────────────────────
//  DTO de escala mensal (modelo completo retornado pelo repositório)
// ─────────────────────────────────────────────────────────────
data class MonthSchedule(
    val colaborador: String,
    val mes: Int,
    val ano: Int,
    val days: List<ShiftDay>
)
