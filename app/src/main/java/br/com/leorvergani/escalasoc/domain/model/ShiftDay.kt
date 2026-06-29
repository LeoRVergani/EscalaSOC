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
}
