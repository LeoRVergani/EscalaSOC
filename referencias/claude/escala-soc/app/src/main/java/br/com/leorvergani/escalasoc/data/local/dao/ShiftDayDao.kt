package br.com.leorvergani.escalasoc.data.local.dao

import androidx.room.*
import br.com.leorvergani.escalasoc.data.local.entity.ShiftAlertEntity
import br.com.leorvergani.escalasoc.data.local.entity.ShiftDayEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ShiftDayDao {

    // ── Inserção / atualização ────────────────────────────

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDay(day: ShiftDayEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDays(days: List<ShiftDayEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAlerts(alerts: List<ShiftAlertEntity>)

    // ── Consultas ─────────────────────────────────────────

    /** Fluxo reativo de todos os dias, ordenados por data */
    @Query("SELECT * FROM shift_days ORDER BY date ASC")
    fun observeAllDays(): Flow<List<ShiftDayEntity>>

    /** Dias de um mês específico (formato: "2026-07") */
    @Query("SELECT * FROM shift_days WHERE date LIKE :yearMonth || '%' ORDER BY date ASC")
    fun observeDaysOfMonth(yearMonth: String): Flow<List<ShiftDayEntity>>

    /** Próximos dias a partir de hoje */
    @Query("SELECT * FROM shift_days WHERE date >= :fromDate ORDER BY date ASC")
    suspend fun getDaysFrom(fromDate: String): List<ShiftDayEntity>

    /** Um dia específico */
    @Query("SELECT * FROM shift_days WHERE date = :date LIMIT 1")
    suspend fun getDayByDate(date: String): ShiftDayEntity?

    /** Alertas de um dia */
    @Query("SELECT * FROM shift_alerts WHERE shiftDate = :date")
    suspend fun getAlertsForDate(date: String): List<ShiftAlertEntity>

    /** Todos os alertas, do mais crítico para o menos */
    @Query("""
        SELECT * FROM shift_alerts 
        ORDER BY 
            CASE severity
                WHEN 'CRITICO' THEN 0
                WHEN 'ATENCAO' THEN 1
                ELSE 2
            END,
            shiftDate ASC
    """)
    fun observeAllAlerts(): Flow<List<ShiftAlertEntity>>

    // ── Limpeza ───────────────────────────────────────────

    @Query("DELETE FROM shift_days")
    suspend fun deleteAllDays()

    @Query("DELETE FROM shift_alerts")
    suspend fun deleteAllAlerts()

    /** Limpa tudo — usado antes de importar nova escala */
    @Transaction
    suspend fun clearAll() {
        deleteAllAlerts()
        deleteAllDays()
    }
}
