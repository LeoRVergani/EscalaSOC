package br.com.leorvergani.escalasoc.data.parser

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * DTOs para desserialização do JSON de escala.
 *
 * Formato compatível com o JSON spec do projeto:
 * {
 *   "colaborador": "lvergani",
 *   "mes": 7,
 *   "ano": 2026,
 *   "geradoEm": "2026-06-24T21:00:00",
 *   "dias": [ ... ]
 * }
 */
@Serializable
data class ScheduleDto(
    val colaborador: String,
    val mes: Int,
    val ano: Int,
    @SerialName("geradoEm")
    val geradoEm: String? = null,
    val dias: List<DayDto>
)

@Serializable
data class DayDto(
    val data: String,         // "2026-07-01" — ISO-8601 local date
    val status: String,       // "TRABALHA", "FOLGA", "FERIAS", etc.
    val turno: String,        // "Manhã", "Tarde", "Noite", "Madrugada", ""
    val inicio: String?,      // "07:00" ou null
    val fim: String?,         // "13:00" ou null
    val viraDia: Boolean = false,
    val alertas: List<String> = emptyList(),
    val observacao: String? = null
)
