package br.com.leorvergani.escalasoc.data.local.database

import androidx.room.TypeConverter
import br.com.leorvergani.escalasoc.domain.model.AlertSeverity
import br.com.leorvergani.escalasoc.domain.model.ShiftType

/**
 * Converters do Room.
 *
 * Room não sabe serializar enums automaticamente: fornecemos conversores
 * String ↔ Enum para ShiftType e AlertSeverity.
 *
 * Para LocalDate e LocalTime usamos strings ISO-8601 diretamente nas
 * entidades (evitando conversores adicionais e tornando o banco
 * legível via SQLite browser).
 */
class Converters {

    // ── ShiftType ────────────────────────────────────────
    @TypeConverter
    fun shiftTypeToString(value: ShiftType): String = value.name

    @TypeConverter
    fun stringToShiftType(value: String): ShiftType =
        ShiftType.entries.firstOrNull { it.name == value } ?: ShiftType.INDEFINIDO

    // ── AlertSeverity ────────────────────────────────────
    @TypeConverter
    fun severityToString(value: AlertSeverity): String = value.name

    @TypeConverter
    fun stringToSeverity(value: String): AlertSeverity =
        AlertSeverity.entries.firstOrNull { it.name == value } ?: AlertSeverity.INFO
}
