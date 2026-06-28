package br.com.leorvergani.escalasoc.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import br.com.leorvergani.escalasoc.domain.model.AlertSeverity
import br.com.leorvergani.escalasoc.domain.model.ShiftType

// ─────────────────────────────────────────────────────────────
//  Entidade principal: um dia na escala
// ─────────────────────────────────────────────────────────────
@Entity(
    tableName = "shift_days",
    indices = [Index(value = ["date"], unique = true)]
)
data class ShiftDayEntity(
    @PrimaryKey
    val date: String,             // ISO-8601: "2026-07-01"
    val shiftType: ShiftType,     // Room usa TypeConverter (ver Converters.kt)
    val startTime: String?,       // "07:00" ou null
    val endTime: String?,         // "13:00" ou null
    val crossesMidnight: Boolean,
    val observacao: String? = null
)

// ─────────────────────────────────────────────────────────────
//  Entidade de alerta associado a um dia
// ─────────────────────────────────────────────────────────────
@Entity(
    tableName = "shift_alerts",
    foreignKeys = [
        ForeignKey(
            entity = ShiftDayEntity::class,
            parentColumns = ["date"],
            childColumns  = ["shiftDate"],
            onDelete = ForeignKey.CASCADE  // apaga alertas ao apagar o dia
        )
    ],
    indices = [Index(value = ["shiftDate"])]
)
data class ShiftAlertEntity(
    @PrimaryKey
    val id: String,               // UUID gerado em ShiftAlertMapper
    val shiftDate: String,        // FK → ShiftDayEntity.date
    val severity: AlertSeverity,  // Room usa TypeConverter
    val title: String,
    val message: String
)
