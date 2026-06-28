package br.com.leorvergani.escalasoc.core

import android.content.Context
import androidx.room.Room
import br.com.leorvergani.escalasoc.data.local.dao.ShiftDayDao
import br.com.leorvergani.escalasoc.data.local.database.AppDatabase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideAppDatabase(@ApplicationContext ctx: Context): AppDatabase =
        Room.databaseBuilder(
            ctx,
            AppDatabase::class.java,
            AppDatabase.DATABASE_NAME
        )
        // Em produção, implemente migrações reais ao incrementar version
        .fallbackToDestructiveMigration(dropAllTables = true)
        .build()

    @Provides
    @Singleton
    fun provideShiftDayDao(db: AppDatabase): ShiftDayDao = db.shiftDayDao()
}
