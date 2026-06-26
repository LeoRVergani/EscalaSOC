package br.com.leorvergani.escalasoc.domain.model

enum class ShiftType(
    val code: String,
    val label: String
) {
    Morning("M", "Manhã"),
    Afternoon("T", "Tarde"),
    Night("N", "Noite"),
    DayOff("F", "Folga"),
    Inconsistency("!", "Inconsistência")
}
