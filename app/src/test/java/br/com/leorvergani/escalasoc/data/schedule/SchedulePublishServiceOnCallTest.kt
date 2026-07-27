package br.com.leorvergani.escalasoc.data.schedule

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import kotlinx.coroutines.runBlocking

/**
 * FASE 7k-3a: `publishOnCallPeriod`/`deactivateOnCallPeriod` precisam ativar/
 * desativar o período E seus `OnCallAssignment` juntos — antes desta correção,
 * só o período mudava de `active`, e os assignments (sempre gravados com
 * `active = false` pelo preview, ver `ScheduleImportPreviewWriter.saveOnCallPreview`)
 * ficavam permanentemente invisíveis para `ActiveScheduleGateway.loadActiveOnCallResult`,
 * que filtra `assignment.active`.
 */
class SchedulePublishServiceOnCallTest {
    private lateinit var onCallRepository: FakeOnCallRepository
    private lateinit var importJobRepository: FakeImportJobRepository
    private lateinit var service: SchedulePublishService

    private val teamId = "soc"

    @Before
    fun setUp() {
        onCallRepository = FakeOnCallRepository()
        importJobRepository = FakeImportJobRepository()
        service = SchedulePublishService(
            scheduleRepository = FakeScheduleRepository(),
            onCallRepository = onCallRepository,
            importJobRepository = importJobRepository
        )
    }

    @Test
    fun `publicar ativa o periodo alvo`() = runBlocking {
        val period = onCallRepository.seedDraftPeriod("p1")
        onCallRepository.seedAssignment(period.periodId, "a1")

        val result = service.publishOnCallPeriod(teamId, period.periodId, "adm@ici.tec.br")

        assertTrue(result.isSuccess)
        assertTrue(onCallRepository.period(period.periodId)!!.active)
    }

    @Test
    fun `publicar ativa todos os assignments do alvo`() = runBlocking {
        val period = onCallRepository.seedDraftPeriod("p1")
        onCallRepository.seedAssignment(period.periodId, "a1")
        onCallRepository.seedAssignment(period.periodId, "a2")

        service.publishOnCallPeriod(teamId, period.periodId, "adm@ici.tec.br").getOrThrow()

        val assignments = onCallRepository.assignmentsFor(period.periodId)
        assertEquals(2, assignments.size)
        assertTrue(assignments.all { it.active })
    }

    @Test
    fun `periodo anterior e desativado ao publicar o novo`() = runBlocking {
        val previous = onCallRepository.seedActivePeriod("prev")
        onCallRepository.seedAssignment(previous.periodId, "prev-a1", active = true)
        val target = onCallRepository.seedDraftPeriod("novo")
        onCallRepository.seedAssignment(target.periodId, "novo-a1")

        service.publishOnCallPeriod(teamId, target.periodId, "adm@ici.tec.br").getOrThrow()

        assertFalse(onCallRepository.period(previous.periodId)!!.active)
        assertTrue(onCallRepository.period(target.periodId)!!.active)
    }

    @Test
    fun `assignments do periodo anterior sao desativados ao publicar o novo`() = runBlocking {
        val previous = onCallRepository.seedActivePeriod("prev")
        onCallRepository.seedAssignment(previous.periodId, "prev-a1", active = true)
        val target = onCallRepository.seedDraftPeriod("novo")
        onCallRepository.seedAssignment(target.periodId, "novo-a1")

        service.publishOnCallPeriod(teamId, target.periodId, "adm@ici.tec.br").getOrThrow()

        assertFalse(onCallRepository.assignmentsFor(previous.periodId).single().active)
    }

    @Test
    fun `desativar periodo tambem desativa seus assignments`() = runBlocking {
        val period = onCallRepository.seedActivePeriod("p1")
        onCallRepository.seedAssignment(period.periodId, "a1", active = true)
        onCallRepository.seedAssignment(period.periodId, "a2", active = true)

        service.deactivateOnCallPeriod(teamId, period.periodId).getOrThrow()

        assertFalse(onCallRepository.period(period.periodId)!!.active)
        assertTrue(onCallRepository.assignmentsFor(period.periodId).all { !it.active })
    }

    @Test
    fun `periodo alvo vazio falha antes de qualquer alteracao`() = runBlocking {
        val previous = onCallRepository.seedActivePeriod("prev")
        onCallRepository.seedAssignment(previous.periodId, "prev-a1", active = true)
        val target = onCallRepository.seedDraftPeriod("vazio") // sem assignments

        val result = service.publishOnCallPeriod(teamId, target.periodId, "adm@ici.tec.br")

        assertTrue(result.isFailure)
        // Nada deve ter sido alterado: período anterior continua ativo, alvo continua inativo.
        assertTrue(onCallRepository.period(previous.periodId)!!.active)
        assertFalse(onCallRepository.period(target.periodId)!!.active)
    }

    @Test
    fun `importJob so vira PUBLISHED apos sucesso`() = runBlocking {
        val period = onCallRepository.seedDraftPeriod("p1", sourceFileId = "sf1")
        onCallRepository.seedAssignment(period.periodId, "a1")
        val job = importJobRepository.seedJob("sf1", SourceFileType.ON_CALL)

        service.publishOnCallPeriod(teamId, period.periodId, "adm@ici.tec.br").getOrThrow()

        assertEquals(ImportJobStatus.PUBLISHED, importJobRepository.job(job.jobId)!!.status)
    }

    @Test
    fun `falha de repositorio nao e reportada como publicacao concluida`() = runBlocking {
        val period = onCallRepository.seedDraftPeriod("p1")
        onCallRepository.seedAssignment(period.periodId, "a1")
        onCallRepository.failNextAssignmentUpsert()

        val result = service.publishOnCallPeriod(teamId, period.periodId, "adm@ici.tec.br")

        assertTrue(result.isFailure)
        assertFalse(onCallRepository.period(period.periodId)!!.active)
    }

    private class FakeScheduleRepository : ScheduleRepository {
        override suspend fun listWorkPatterns(teamId: String) = Result.success(emptyList<WorkPattern>())
        override suspend fun getWorkPatternById(teamId: String, patternId: String) = Result.success<WorkPattern?>(null)
        override suspend fun upsertWorkPattern(pattern: WorkPattern) = Result.success(Unit)
        override suspend fun listShiftDefinitions(teamId: String) = Result.success(emptyList<ShiftDefinition>())
        override suspend fun upsertShiftDefinition(shift: ShiftDefinition) = Result.success(Unit)
        override suspend fun listSchedulePeriods(teamId: String) = Result.success(emptyList<SchedulePeriod>())
        override suspend fun getActiveSchedulePeriod(teamId: String) = Result.success<SchedulePeriod?>(null)
        override suspend fun upsertSchedulePeriod(period: SchedulePeriod) = Result.success(Unit)
        override suspend fun listScheduleAssignments(teamId: String, periodId: String) = Result.success(emptyList<ScheduleAssignment>())
        override suspend fun listScheduleAssignmentsForMember(teamId: String, periodId: String, memberId: String) =
            Result.success(emptyList<ScheduleAssignment>())
        override suspend fun upsertScheduleAssignment(assignment: ScheduleAssignment) = Result.success(Unit)
    }

    private class FakeOnCallRepository : OnCallRepository {
        private val periods = linkedMapOf<String, OnCallPeriod>()
        private val assignments = linkedMapOf<String, OnCallAssignment>()
        private var failNextAssignmentUpsert = false

        fun failNextAssignmentUpsert() {
            failNextAssignmentUpsert = true
        }

        fun period(periodId: String): OnCallPeriod? = periods[periodId]
        fun assignmentsFor(periodId: String): List<OnCallAssignment> = assignments.values.filter { it.periodId == periodId }
        fun job(jobId: String) = periods[jobId]

        fun seedDraftPeriod(periodId: String, sourceFileId: String? = null): OnCallPeriod {
            val now = Instant.now()
            val period = OnCallPeriod(
                periodId = periodId,
                teamId = "soc",
                name = "Plantão $periodId",
                startDate = LocalDate.of(2026, 7, 26),
                endDate = LocalDate.of(2026, 8, 25),
                sourceType = ScheduleSourceType.MANUAL_IMPORT,
                active = false,
                sourceFileId = sourceFileId,
                createdAt = now,
                updatedAt = now
            )
            periods[periodId] = period
            return period
        }

        fun seedActivePeriod(periodId: String): OnCallPeriod {
            val period = seedDraftPeriod(periodId).copy(active = true)
            periods[periodId] = period
            return period
        }

        fun seedAssignment(periodId: String, onCallId: String, active: Boolean = false): OnCallAssignment {
            val now = Instant.now()
            val assignment = OnCallAssignment(
                onCallId = onCallId,
                teamId = "soc",
                periodId = periodId,
                scaleName = "lvergani",
                startDateTime = LocalDateTime.of(2026, 7, 26, 8, 0),
                endDateTime = LocalDateTime.of(2026, 7, 26, 18, 0),
                label = "Plantão",
                active = active,
                createdAt = now,
                updatedAt = now
            )
            assignments[onCallId] = assignment
            return assignment
        }

        override suspend fun listOnCallPeriods(teamId: String): Result<List<OnCallPeriod>> =
            Result.success(periods.values.filter { it.teamId == teamId }.toList())

        override suspend fun getActiveOnCallPeriod(teamId: String): Result<OnCallPeriod?> =
            Result.success(periods.values.firstOrNull { it.teamId == teamId && it.active })

        override suspend fun upsertOnCallPeriod(period: OnCallPeriod): Result<Unit> {
            periods[period.periodId] = period
            return Result.success(Unit)
        }

        override suspend fun listOnCallAssignments(teamId: String, periodId: String): Result<List<OnCallAssignment>> =
            Result.success(assignments.values.filter { it.teamId == teamId && it.periodId == periodId })

        override suspend fun upsertOnCallAssignment(assignment: OnCallAssignment): Result<Unit> {
            if (failNextAssignmentUpsert) {
                failNextAssignmentUpsert = false
                return Result.failure(IllegalStateException("Falha simulada de gravação."))
            }
            assignments[assignment.onCallId] = assignment
            return Result.success(Unit)
        }
    }

    private class FakeImportJobRepository : ImportJobRepository {
        private val jobs = linkedMapOf<String, ImportJob>()
        private var counter = 0

        fun job(jobId: String) = jobs[jobId]

        fun seedJob(sourceFileId: String, importType: SourceFileType): ImportJob {
            val now = Instant.now()
            val job = ImportJob(
                jobId = "job-$sourceFileId",
                teamId = "soc",
                sourceFileId = sourceFileId,
                importType = importType,
                startedAt = now,
                status = ImportJobStatus.PREVIEW_READY,
                createdAt = now,
                updatedAt = now
            )
            jobs[job.jobId] = job
            return job
        }

        override fun newImportJobId(): String = "job-${counter++}"

        override suspend fun listImportJobs(teamId: String): Result<List<ImportJob>> =
            Result.success(jobs.values.filter { it.teamId == teamId })

        override suspend fun getImportJobById(teamId: String, jobId: String): Result<ImportJob?> =
            Result.success(jobs[jobId])

        override suspend fun upsertImportJob(job: ImportJob): Result<Unit> {
            jobs[job.jobId] = job
            return Result.success(Unit)
        }
    }
}
