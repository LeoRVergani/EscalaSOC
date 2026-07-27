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

    /**
     * FASE 7k-3a: `OnCallAssignment` (ao contrário de `ScheduleAssignment`, que não
     * tem campo `active`) carrega seu próprio `active`, sempre gravado como `false`
     * pelo preview (`ScheduleImportPreviewWriter.saveOnCallPreview`). Publicar só o
     * período deixava os assignments permanentemente inativos — o app nunca via o
     * plantão publicado, mesmo com o período `active = true`
     * (`ActiveScheduleGateway.loadActiveOnCallResult` filtra `assignment.active`).
     * Por isso a publicação/desativação aqui precisa ativar/desativar período E
     * assignments juntos.
     *
     * Sem transação real disponível nos repositórios atuais: todas as leituras e
     * validações abaixo acontecem antes de qualquer gravação, para reduzir (sem
     * eliminar) o risco de estado parcial se uma escrita falhar no meio do caminho.
     */
    suspend fun publishOnCallPeriod(
        teamId: String,
        periodId: String,
        publishedBy: String?
    ): Result<Unit> = runCatching {
        withContext(Dispatchers.IO) {
            val periods = onCallRepository.listOnCallPeriods(teamId).getOrThrow()
            val target = periods.firstOrNull { it.periodId == periodId }
                ?: error("Período de plantão não encontrado.")
            val targetAssignments = onCallRepository.listOnCallAssignments(teamId, periodId).getOrThrow()
            if (targetAssignments.isEmpty()) {
                error("Período de plantão não possui plantões associados; publicação abortada.")
            }

            val periodsToDeactivate = periods.filter { it.active && it.periodId != periodId }
            val assignmentsToDeactivate = periodsToDeactivate.associateWith { period ->
                onCallRepository.listOnCallAssignments(teamId, period.periodId).getOrThrow().filter { it.active }
            }

            // Só gravações a partir daqui — leituras e validações já concluídas acima.
            val now = Instant.now()

            periodsToDeactivate.forEach { period ->
                assignmentsToDeactivate.getValue(period).forEach { assignment ->
                    onCallRepository.upsertOnCallAssignment(assignment.copy(active = false, updatedAt = now)).getOrThrow()
                }
                onCallRepository.upsertOnCallPeriod(period.copy(active = false, updatedAt = now)).getOrThrow()
            }

            targetAssignments.forEach { assignment ->
                onCallRepository.upsertOnCallAssignment(assignment.copy(active = true, updatedAt = now)).getOrThrow()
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
            val assignments = onCallRepository
                .listOnCallAssignments(teamId, periodId)
                .getOrThrow()
                .filter { it.active }

            val now = Instant.now()
            assignments.forEach { assignment ->
                onCallRepository.upsertOnCallAssignment(assignment.copy(active = false, updatedAt = now)).getOrThrow()
            }
            onCallRepository
                .upsertOnCallPeriod(period.copy(active = false, updatedAt = now))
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
