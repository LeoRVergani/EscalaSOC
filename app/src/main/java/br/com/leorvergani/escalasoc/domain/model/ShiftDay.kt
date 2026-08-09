package br.com.leorvergani.escalasoc.domain.model

import java.time.LocalDate

data class ShiftDay(
    val date: LocalDate,
    val dayOfWeek: String = "",
    val type: ShiftType,
    val status: String = type.label,
    val label: String = type.label,
    val startTime: String? = null,
    val endTime: String? = null,
    val crossesMidnight: Boolean = type.crossesMidnightByDefault,
    val sourceStatus: String? = null,
    val notes: String? = null,
    val teamMembers: List<String> = emptyList(),
    val isRealData: Boolean = false,
    val alerts: List<ShiftAlert> = emptyList()
) {
    val timeLabel: String
        get() = if (startTime != null && endTime != null) "$startTime → $endTime" else label

    /** Verdadeiro quando há horário real (turno de trabalho) — usado para não repetir [label] como se fosse horário (ex.: "DF"/"DF"). */
    val hasTimeRange: Boolean
        get() = startTime != null && endTime != null

    /** "M · Manhã" — código bruto só quando o catálogo não resolveu uma descrição melhor (seção 8/9/10 da FASE 7K-3E). */
    val codeAndLabel: String
        get() = if (label.isBlank() || label.equals(type.code, ignoreCase = true)) type.code else "${type.code} · $label"
}
