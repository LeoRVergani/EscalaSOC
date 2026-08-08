package br.com.leorvergani.escalasoc.data.escalaici

/** Espelha um item de `tiposTurno` do Escala-ICI (`packages/contrato/src/tipos.ts`, `TipoTurno`). */
data class TipoTurnoEscalaIci(
    val codigo: String,
    val descricao: String,
    val categoria: String,
    val horaInicio: String?,
    val horaFim: String?,
    val duracaoMinutos: Int,
    val viraDia: Boolean,
    val contaComoPlantao: Boolean
)
