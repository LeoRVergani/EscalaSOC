package br.com.leorvergani.escalasoc.domain.model

enum class ShiftType(
    val code: String,
    val label: String,
    val isWorkShift: Boolean,
    val crossesMidnightByDefault: Boolean = false
) {
    MANHA("M", "Manhã", true),
    TARDE("T", "Tarde", true),
    NOITE("N", "Noite", true, crossesMidnightByDefault = true),
    MADRUGADA("Md", "Madrugada", true),
    FOLGA("F", "Folga", false),
    FERIAS("X", "Férias", false),
    BH("BH", "BH", false),
    ANIVERSARIO("An", "Aniversário", false),
    HORA_EXTRA("HE", "Hora extra", true),
    AFASTAMENTO("Af", "Afastamento", false),
    INCONSISTENCIA("!", "Inconsistência", false),
    INDEFINIDO("?", "Indefinido", false)
}
