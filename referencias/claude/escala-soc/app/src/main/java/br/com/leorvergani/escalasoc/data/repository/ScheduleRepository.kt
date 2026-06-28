package br.com.leorvergani.escalasoc.data.repository

import br.com.leorvergani.escalasoc.data.local.dao.ShiftDayDao
import br.com.leorvergani.escalasoc.data.local.entity.ShiftAlertEntity
import br.com.leorvergani.escalasoc.data.local.entity.ShiftDayEntity
import br.com.leorvergani.escalasoc.data.parser.FakeScheduleData
import br.com.leorvergani.escalasoc.data.parser.JsonScheduleParser
import br.com.leorvergani.escalasoc.domain.model.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ScheduleRepository @Inject constructor(
    private val dao: ShiftDayDao,
    private val parser: JsonScheduleParser
) {

    private val timeFmt = DateTimeFormatter.ofPattern("HH:mm")

    // ── Observação reativa ────────────────────────────────

    /** Flow de todos os ShiftDays armazenados no banco */
    fun observeAllDays(): Flow<List<ShiftDay>> =
        dao.observeAllDays().map { entities -> entities.map { it.toDomain() } }

    /** Flow de dias de um mês ("2026-07") */
    fun observeDaysOfMonth(yearMonth: String): Flow<List<ShiftDay>> =
        dao.observeDaysOfMonth(yearMonth).map { entities -> entities.map { it.toDomain() } }

    /** Flow de todos os alertas do banco */
    fun observeAllAlerts(): Flow<List<ShiftAlert>> =
        dao.observeAllAlerts().map { entities -> entities.map { it.toDomain() } }

    // ── Importação ────────────────────────────────────────

    /**
     * Carrega a escala fake em memória para testes iniciais.
     * Substitua por [importFromJson] com o JSON real.
     */
    suspend fun loadFakeData() {
        importFromJson(br.com.leorvergani.escalasoc.data.parser.FAKE_SCHEDULE_JSON)
    }

    /**
     * Parseia e persiste uma escala a partir de JSON cru.
     * Apaga dados anteriores do mês antes de inserir.
     */
    suspend fun importFromJson(rawJson: String) {
        val dto = parser.parseJson(rawJson)
        val (days, alerts) = parser.toEntities(dto)
        dao.clearAll()
        dao.insertDays(days)
        dao.insertAlerts(alerts)
    }

    /**
     * Retorna os dias a partir de hoje para uso nos use cases.
     * Operação suspendida (não é Flow — chamada pontual).
     */
    suspend fun getUpcomingDays(from: LocalDate = LocalDate.now()): List<ShiftDay> {
        val fromStr = from.toString()
        return dao.getDaysFrom(fromStr).map { it.toDomain() }
    }

    /**
     * Retorna todos os dias do banco como lista para uso nos use cases.
     */
    suspend fun getAllDays(): List<ShiftDay> =
        dao.getDaysFrom("1970-01-01").map { it.toDomain() }

    // ── Mappers Entity → Domain ───────────────────────────

    private fun ShiftDayEntity.toDomain(): ShiftDay = ShiftDay(
        date            = LocalDate.parse(date),
        type            = shiftType,
        startTime       = startTime?.let { LocalTime.parse(it, timeFmt) },
        endTime         = endTime?.let   { LocalTime.parse(it, timeFmt) },
        crossesMidnight = crossesMidnight,
        observacao      = observacao
        // Alertas são carregados separadamente via Flow de alertas
    )

    private fun ShiftAlertEntity.toDomain(): ShiftAlert = ShiftAlert(
        id       = id,
        date     = LocalDate.parse(shiftDate),
        severity = severity,
        title    = title,
        message  = message
    )
}
