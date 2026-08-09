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
    val alerts: List<ShiftAlert> = emptyList(),
    /**
     * Código real do contrato Firebase (`Dia.c`, ex.: "DF", "MD") quando a
     * origem é [EscalaIciScheduleMapper] — nulo para escalas locais/XLS.
     * NUNCA usar [type]`.code` (rótulo interno legado de [ShiftType], ex.:
     * `FOLGA.code == "F"`) para representar esse código: os dois divergem
     * para vários turnos (FOLGA/DF, FERIAS/X, etc.) e misturá-los produzia
     * "F · DF" em vez de "DF · <descrição>" (bug real da revisão 7K-3E-R2).
     */
    val sourceCode: String? = null
) {
    val timeLabel: String
        get() = if (startTime != null && endTime != null) "$startTime → $endTime" else label

    /** Verdadeiro quando há horário real (turno de trabalho) — usado para não repetir [label] como se fosse horário (ex.: "DF"/"DF"). */
    val hasTimeRange: Boolean
        get() = startTime != null && endTime != null

    /** Código a exibir: o real do Firebase quando disponível, senão o código interno legado (escalas locais/XLS). */
    private val displayCode: String
        get() = sourceCode ?: type.code

    /** "M · Manhã" — código bruto só quando o catálogo não resolveu uma descrição melhor (seção 8/9/10 da FASE 7K-3E). */
    val codeAndLabel: String
        get() = if (label.isBlank() || label.equals(displayCode, ignoreCase = true)) displayCode else "$displayCode · $label"
}
