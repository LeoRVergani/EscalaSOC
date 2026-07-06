package br.com.leorvergani.escalasoc.data.schedule

import java.time.Instant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class SchedulePublishService(
    private val scheduleRepository: ScheduleRepository = FirestoreScheduleRepository(),
    private val onCallRepository: OnCallRepository = FirestoreOnCallRepository(),
    private val importJobRepository: ImportJobRepository = FirestoreImportJobRepository()
) {
    suspend fun publishSchedulePeriod(
        teamId: String,
        periodId: String,
        publishedBy: String?
    ): Result<Unit> = runCatching {
        withContext(Dispatchers.IO) {
            val periods = scheduleRepository.listSchedulePeriods(teamId).getOrThrow()
            val target = periods.firstOrNull { it.periodId == periodId }
                ?: error("Período de escala não encontrado.")
            val now = Instant.now()

            periods
                .filter { it.active && it.periodId != periodId }
                .forEach { period ->
                    scheduleRepository
                        .upsertSchedulePeriod(period.copy(active = false, updatedAt = now))
                        .getOrThrow()
                }

            scheduleRepository
                .upsertSchedulePeriod(
                    target.copy(
                        active = true,
                        publishedAt = now,
                        publishedBy = publishedBy,
                        updatedAt = now
                    )
                )
                .getOrThrow()

            findImportJob(teamId, target.sourceFileId, SourceFileType.SCALE)?.let { job ->
                importJobRepository
                    .upsertImportJob(
                        job.copy(
                            status = ImportJobStatus.PUBLISHED,
                            finishedAt = now,
                            updatedAt = now
                        )
                    )
                    .getOrThrow()
            }
        }
    }

    suspend fun deactivateSchedulePeriod(teamId: String, periodId: String): Result<Unit> = runCatching {
        withContext(Dispatchers.IO) {
            val period = scheduleRepository
                .listSchedulePeriods(teamId)
                .getOrThrow()
                .firstOrNull { it.periodId == periodId }
                ?: error("Período de escala não encontrado.")

            scheduleRepository
                .upsertSchedulePeriod(period.copy(active = false, updatedAt = Instant.now()))
                .getOrThrow()
        }
    }

    suspend fun publishOnCallPeriod(
        teamId: String,
        periodId: String,
        publishedBy: String?
    ): Result<Unit> = runCatching {
        withContext(Dispatchers.IO) {
            val periods = onCallRepository.listOnCallPeriods(teamId).getOrThrow()
            val target = periods.firstOrNull { it.periodId == periodId }
                ?: error("Período de plantão não encontrado.")
            val now = Instant.now()

            periods
                .filter { it.active && it.periodId != periodId }
                .forEach { period ->
                    onCallRepository
                        .upsertOnCallPeriod(period.copy(active = false, updatedAt = now))
                        .getOrThrow()
                }

            onCallRepository
                .upsertOnCallPeriod(
                    target.copy(
                        active = true,
                        publishedAt = now,
                        publishedBy = publishedBy,
                        updatedAt = now
                    )
                )
                .getOrThrow()

            findImportJob(teamId, target.sourceFileId, SourceFileType.ON_CALL)?.let { job ->
                importJobRepository
                    .upsertImportJob(
                        job.copy(
                            status = ImportJobStatus.PUBLISHED,
                            finishedAt = now,
                            updatedAt = now
                        )
                    )
                    .getOrThrow()
            }
        }
    }

    suspend fun deactivateOnCallPeriod(teamId: String, periodId: String): Result<Unit> = runCatching {
        withContext(Dispatchers.IO) {
            val period = onCallRepository
                .listOnCallPeriods(teamId)
                .getOrThrow()
                .firstOrNull { it.periodId == periodId }
                ?: error("Período de plantão não encontrado.")

            onCallRepository
                .upsertOnCallPeriod(period.copy(active = false, updatedAt = Instant.now()))
                .getOrThrow()
        }
    }

    private suspend fun findImportJob(
        teamId: String,
        sourceFileId: String?,
        importType: SourceFileType
    ): ImportJob? {
        val normalizedSourceFileId = sourceFileId?.takeIf { it.isNotBlank() } ?: return null
        return importJobRepository
            .listImportJobs(teamId)
            .getOrNull()
            .orEmpty()
            .firstOrNull { job ->
                job.sourceFileId == normalizedSourceFileId && job.importType == importType
            }
    }
}
