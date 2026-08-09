package br.com.leorvergani.escalasoc.domain.model

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

/**
 * Uma célula da grade do calendário por competência — `date == null` marca
 * uma célula de preenchimento só para completar a semana (fora do período:
 * nunca clicável, nunca com turno, nunca em "Quem trabalha nesse dia").
 */
data class PeriodCalendarCell(val date: LocalDate?)

/**
 * Monta a grade do calendário para o PERÍODO da competência operacional
 * (ex.: 26/07 a 25/08), nunca por mês civil (FASE 7K-3F). `periodStart`/
 * `periodEnd` são sempre os já resolvidos por quem chama (`ScaleParseResult`)
 * — esta função nunca recalcula a regra 26→25, só formata o intervalo em
 * semanas completas. A primeira data é alinhada ao seu dia real da semana
 * (DOM=0 .. SÁB=6, mesma ordem de `weekHeaders`); a última linha é
 * completada com células de preenchimento.
 */
fun buildPeriodCalendarGrid(periodStart: LocalDate, periodEnd: LocalDate): List<PeriodCalendarCell> {
    require(!periodEnd.isBefore(periodStart)) { "periodEnd não pode ser anterior a periodStart." }
    val startOffset = periodStart.dayOfWeek.value % 7
    val totalDays = ChronoUnit.DAYS.between(periodStart, periodEnd).toInt() + 1
    val totalCells = ((startOffset + totalDays + 6) / 7) * 7
    return (0 until totalCells).map { index ->
        val dayIndex = index - startOffset
        PeriodCalendarCell(date = if (dayIndex in 0 until totalDays) periodStart.plusDays(dayIndex.toLong()) else null)
    }
}

/**
 * Título do cabeçalho do calendário a partir do período já resolvido —
 * "Julho — agosto de 2026" quando os meses diferem no mesmo ano, "Dezembro
 * de 2026 — janeiro de 2027" quando atravessa o ano, ou só "Agosto de 2026"
 * quando início e fim caem no mesmo mês. Nunca recalcula `periodStart`/
 * `periodEnd` — só formata.
 */
fun competenciaHeaderLabel(periodStart: LocalDate, periodEnd: LocalDate): String {
    val locale = Locale.forLanguageTag("pt-BR")
    val formatter = DateTimeFormatter.ofPattern("MMMM", locale)
    fun mes(date: LocalDate) = date.format(formatter)
    fun mesCapitalizado(date: LocalDate) = mes(date).replaceFirstChar { it.uppercase(locale) }
    return when {
        periodStart.year == periodEnd.year && periodStart.month == periodEnd.month ->
            "${mesCapitalizado(periodStart)} de ${periodStart.year}"
        periodStart.year == periodEnd.year ->
            "${mesCapitalizado(periodStart)} — ${mes(periodEnd)} de ${periodEnd.year}"
        else ->
            "${mesCapitalizado(periodStart)} de ${periodStart.year} — ${mes(periodEnd)} de ${periodEnd.year}"
    }
}
