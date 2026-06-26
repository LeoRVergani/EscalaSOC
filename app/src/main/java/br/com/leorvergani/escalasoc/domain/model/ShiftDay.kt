package br.com.leorvergani.escalasoc.domain.model

import java.time.LocalDate

data class ShiftDay(
    val date: LocalDate,
    val type: ShiftType,
    val startTime: String? = null,
    val endTime: String? = null,
    val notes: String? = null
)
