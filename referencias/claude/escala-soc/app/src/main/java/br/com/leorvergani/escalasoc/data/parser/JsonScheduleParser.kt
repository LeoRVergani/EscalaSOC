package br.com.leorvergani.escalasoc.data.parser

import br.com.leorvergani.escalasoc.data.local.entity.ShiftAlertEntity
import br.com.leorvergani.escalasoc.data.local.entity.ShiftDayEntity
import br.com.leorvergani.escalasoc.domain.model.*
import kotlinx.serialization.json.Json
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Responsável por:
 * 1. Parsear o JSON cru → ScheduleDto
 * 2. Mapear ScheduleDto → entidades Room
 * 3. Mapear ScheduleDto → modelos de domínio
 */
@Singleton
class JsonScheduleParser @Inject constructor() {

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    private val timeFormatter = DateTimeFormatter.ofPattern("HH:mm")

    // ── Parse principal ───────────────────────────────────

    fun parseJson(rawJson: String): ScheduleDto =
        json.decodeFromString(ScheduleDto.serializer(), rawJson)

    // ── DTO → Entidades Room ──────────────────────────────

    fun toEntities(dto: ScheduleDto): Pair<List<ShiftDayEntity>, List<ShiftAlertEntity>> {
        val dayEntities   = mutableListOf<ShiftDayEntity>()
        val alertEntities = mutableListOf<ShiftAlertEntity>()

        dto.dias.forEach { dayDto ->
            val shiftType = resolveShiftType(dayDto)
            dayEntities += ShiftDayEntity(
                date           = dayDto.data,
                shiftType      = shiftType,
                startTime      = dayDto.inicio,
                endTime        = dayDto.fim,
                crossesMidnight = dayDto.viraDia,
                observacao     = dayDto.observacao
            )
            // Alertas declarados no JSON
            dayDto.alertas.forEach { alertMsg ->
                alertEntities += ShiftAlertEntity(
                    id        = UUID.randomUUID().toString(),
                    shiftDate = dayDto.data,
                    severity  = resolveSeverityFromMessage(alertMsg),
                    title     = extractAlertTitle(alertMsg),
                    message   = alertMsg
                )
            }
        }
        return dayEntities to alertEntities
    }

    // ── DTO → Modelos de domínio ──────────────────────────

    fun toDomain(dto: ScheduleDto): MonthSchedule {
        val days = dto.dias.map { dayDto ->
            val shiftType = resolveShiftType(dayDto)
            val localDate = LocalDate.parse(dayDto.data)
            val startTime = dayDto.inicio?.let { LocalTime.parse(it, timeFormatter) }
            val endTime   = dayDto.fim?.let { LocalTime.parse(it, timeFormatter) }

            val alerts = dayDto.alertas.mapIndexed { idx, msg ->
                ShiftAlert(
                    id       = "${dayDto.data}_$idx",
                    date     = localDate,
                    severity = resolveSeverityFromMessage(msg),
                    title    = extractAlertTitle(msg),
                    message  = msg
                )
            }
            ShiftDay(
                date            = localDate,
                type            = shiftType,
                startTime       = startTime,
                endTime         = endTime,
                crossesMidnight = dayDto.viraDia,
                alerts          = alerts,
                observacao      = dayDto.observacao
            )
        }
        return MonthSchedule(
            colaborador = dto.colaborador,
            mes         = dto.mes,
            ano         = dto.ano,
            days        = days
        )
    }

    // ── Helpers privados ──────────────────────────────────

    private fun resolveShiftType(day: DayDto): ShiftType {
        return when {
            day.status.equals("FOLGA", ignoreCase = true)       -> ShiftType.FOLGA
            day.status.equals("FERIAS", ignoreCase = true)      -> ShiftType.FERIAS
            day.status.equals("BH", ignoreCase = true)          -> ShiftType.BH
            day.status.equals("AFASTAMENTO", ignoreCase = true) -> ShiftType.AFASTAMENTO
            day.status.equals("ATESTADO", ignoreCase = true)    -> ShiftType.AFASTAMENTO
            day.status.equals("ANIVERSARIO", ignoreCase = true) -> ShiftType.ANIVERSARIO
            day.status.equals("HORA_EXTRA", ignoreCase = true)  -> ShiftType.HORA_EXTRA
            day.status.equals("TRABALHA", ignoreCase = true)    -> {
                when {
                    day.turno.contains("Manhã", ignoreCase = true) ||
                    day.turno.contains("Manha", ignoreCase = true)      -> ShiftType.MANHA
                    day.turno.contains("Tarde", ignoreCase = true)      -> ShiftType.TARDE
                    day.turno.contains("Noite", ignoreCase = true)      -> ShiftType.NOITE
                    day.turno.contains("Madrugada", ignoreCase = true)  -> ShiftType.MADRUGADA
                    else                                                 -> ShiftType.INDEFINIDO
                }
            }
            else -> ShiftType.INDEFINIDO
        }
    }

    private fun resolveSeverityFromMessage(msg: String): AlertSeverity = when {
        msg.contains("inconsistência", ignoreCase = true) ||
        msg.contains("inconsistencia", ignoreCase = true)   -> AlertSeverity.CRITICO
        msg.contains("11h", ignoreCase = true) ||
        msg.contains("6x1", ignoreCase = true)              -> AlertSeverity.ATENCAO
        else                                                 -> AlertSeverity.INFO
    }

    private fun extractAlertTitle(msg: String): String = when {
        msg.contains("11h", ignoreCase = true)       -> "Descanso insuficiente"
        msg.contains("6x1", ignoreCase = true)       -> "Regra 6x1"
        msg.contains("inconsistên", ignoreCase = true) -> "Inconsistência de escala"
        msg.contains("alteração", ignoreCase = true) -> "Alteração de escala"
        else                                         -> "Alerta"
    }
}
