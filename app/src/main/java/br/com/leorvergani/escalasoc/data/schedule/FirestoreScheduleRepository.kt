package br.com.leorvergani.escalasoc.data.schedule

import com.google.android.gms.tasks.Task
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.QuerySnapshot
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext

class FirestoreScheduleRepository(
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
) : ScheduleRepository {
    private val workPatternsCollection get() = firestore.collection(WorkPatternsCollectionName)
    private val shiftDefinitionsCollection get() = firestore.collection(ShiftDefinitionsCollectionName)
    private val schedulePeriodsCollection get() = firestore.collection(SchedulePeriodsCollectionName)
    private val scheduleAssignmentsCollection get() = firestore.collection(ScheduleAssignmentsCollectionName)

    override suspend fun listWorkPatterns(teamId: String): Result<List<WorkPattern>> = runCatching {
        withContext(Dispatchers.IO) {
            fetchWorkPatterns(teamId)
        }
    }

    override suspend fun getWorkPatternById(teamId: String, patternId: String): Result<WorkPattern?> = runCatching {
        withContext(Dispatchers.IO) {
            workPatternsCollection
                .document(patternId)
                .get()
                .awaitTask()
                .toWorkPatternOrNull()
                ?.takeIf { it.teamId == teamId }
        }
    }

    override suspend fun upsertWorkPattern(pattern: WorkPattern): Result<Unit> = runCatching {
        withContext(Dispatchers.IO) {
            workPatternsCollection.document(pattern.patternId).set(pattern.toFirestoreMap()).awaitTask()
        }
    }

    override suspend fun listShiftDefinitions(teamId: String): Result<List<ShiftDefinition>> = runCatching {
        withContext(Dispatchers.IO) {
            fetchShiftDefinitions(teamId)
        }
    }

    override suspend fun upsertShiftDefinition(shift: ShiftDefinition): Result<Unit> = runCatching {
        withContext(Dispatchers.IO) {
            shiftDefinitionsCollection.document(shift.shiftId).set(shift.toFirestoreMap()).awaitTask()
        }
    }

    override suspend fun listSchedulePeriods(teamId: String): Result<List<SchedulePeriod>> = runCatching {
        withContext(Dispatchers.IO) {
            fetchSchedulePeriods(teamId)
        }
    }

    override suspend fun getActiveSchedulePeriod(teamId: String): Result<SchedulePeriod?> = runCatching {
        withContext(Dispatchers.IO) {
            fetchSchedulePeriods(teamId).firstOrNull { it.active }
        }
    }

    override suspend fun upsertSchedulePeriod(period: SchedulePeriod): Result<Unit> = runCatching {
        withContext(Dispatchers.IO) {
            schedulePeriodsCollection.document(period.periodId).set(period.toFirestoreMap()).awaitTask()
        }
    }

    override suspend fun listScheduleAssignments(
        teamId: String,
        periodId: String
    ): Result<List<ScheduleAssignment>> = runCatching {
        withContext(Dispatchers.IO) {
            fetchScheduleAssignments(teamId)
                .filter { it.periodId == periodId }
                .sortedWith(compareBy<ScheduleAssignment> { it.date }.thenBy { it.scaleName })
        }
    }

    override suspend fun listScheduleAssignmentsForMember(
        teamId: String,
        periodId: String,
        memberId: String
    ): Result<List<ScheduleAssignment>> = runCatching {
        withContext(Dispatchers.IO) {
            fetchScheduleAssignments(teamId)
                .filter { it.periodId == periodId && it.memberId == memberId }
                .sortedBy { it.date }
        }
    }

    override suspend fun upsertScheduleAssignment(assignment: ScheduleAssignment): Result<Unit> = runCatching {
        withContext(Dispatchers.IO) {
            scheduleAssignmentsCollection.document(assignment.assignmentId).set(assignment.toFirestoreMap()).awaitTask()
        }
    }

    private suspend fun fetchWorkPatterns(teamId: String): List<WorkPattern> {
        return workPatternsCollection
            .whereEqualTo("teamId", teamId)
            .get()
            .awaitTask()
            .toWorkPatterns()
            .sortedBy { it.name }
    }

    private suspend fun fetchShiftDefinitions(teamId: String): List<ShiftDefinition> {
        return shiftDefinitionsCollection
            .whereEqualTo("teamId", teamId)
            .get()
            .awaitTask()
            .toShiftDefinitions()
            .sortedBy { it.name }
    }

    private suspend fun fetchSchedulePeriods(teamId: String): List<SchedulePeriod> {
        return schedulePeriodsCollection
            .whereEqualTo("teamId", teamId)
            .get()
            .awaitTask()
            .toSchedulePeriods()
            .sortedByDescending { it.startDate }
    }

    private suspend fun fetchScheduleAssignments(teamId: String): List<ScheduleAssignment> {
        return scheduleAssignmentsCollection
            .whereEqualTo("teamId", teamId)
            .get()
            .awaitTask()
            .toScheduleAssignments()
    }

    private fun QuerySnapshot.toWorkPatterns(): List<WorkPattern> {
        return documents.mapNotNull { it.toWorkPatternOrNull() }
    }

    private fun QuerySnapshot.toShiftDefinitions(): List<ShiftDefinition> {
        return documents.mapNotNull { it.toShiftDefinitionOrNull() }
    }

    private fun QuerySnapshot.toSchedulePeriods(): List<SchedulePeriod> {
        return documents.mapNotNull { it.toSchedulePeriodOrNull() }
    }

    private fun QuerySnapshot.toScheduleAssignments(): List<ScheduleAssignment> {
        return documents.mapNotNull { it.toScheduleAssignmentOrNull() }
    }

    private suspend fun <T> Task<T>.awaitTask(): T {
        return suspendCancellableCoroutine { continuation ->
            addOnSuccessListener { result ->
                if (continuation.isActive) continuation.resume(result)
            }
            addOnFailureListener { exception ->
                if (continuation.isActive) continuation.resumeWithException(exception)
            }
            addOnCanceledListener {
                if (continuation.isActive) {
                    continuation.resumeWithException(IllegalStateException("Operação Firestore cancelada."))
                }
            }
        }
    }

    private companion object {
        const val WorkPatternsCollectionName = "work_patterns"
        const val ShiftDefinitionsCollectionName = "shift_definitions"
        const val SchedulePeriodsCollectionName = "schedule_periods"
        const val ScheduleAssignmentsCollectionName = "schedule_assignments"
    }
}
