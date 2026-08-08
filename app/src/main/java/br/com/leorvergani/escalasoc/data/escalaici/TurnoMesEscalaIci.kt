package br.com.leorvergani.escalasoc.data.escalaici

/** Espelha um valor de `TurnosMes.dias` (`packages/contrato/src/tipos.ts`, `Dia`): `c/i/f/m/vd`. */
data class DiaEscalaIci(
    val codigo: String,
    val horaInicio: String?,
    val horaFim: String?,
    val minutos: Int?,
    val viraDia: Boolean?
)

/** Espelha `turnosMes/{equipeId}_{login}_{competencia}` do Escala-ICI (`packages/contrato/src/tipos.ts`, `TurnosMes`). */
data class TurnoMesEscalaIci(
    val login: String,
    val equipeId: String,
    val competencia: String,
    val periodoInicio: String,
    val periodoFim: String,
    val status: String,
    val dias: Map<String, DiaEscalaIci>
)
