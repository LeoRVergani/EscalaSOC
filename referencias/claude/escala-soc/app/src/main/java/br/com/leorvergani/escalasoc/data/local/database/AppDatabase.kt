package br.com.leorvergani.escalasoc.data.local.database

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import br.com.leorvergani.escalasoc.data.local.dao.ShiftDayDao
import br.com.leorvergani.escalasoc.data.local.entity.ShiftAlertEntity
import br.com.leorvergani.escalasoc.data.local.entity.ShiftDayEntity

@Database(
    entities = [
        ShiftDayEntity::class,
        ShiftAlertEntity::class
    ],
    version = 1,
    exportSchema = true   // schemas exportados para $projectDir/schemas (veja build.gradle.kts)
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {

    abstract fun shiftDayDao(): ShiftDayDao

    companion object {
        const val DATABASE_NAME = "escala_soc.db"
    }
}
