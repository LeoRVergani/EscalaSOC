package br.com.leorvergani.escalasoc.data.schedule

import com.google.android.gms.tasks.Task
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.QuerySnapshot
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext

class FirestoreOnCallRepository(
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
) : OnCallRepository {
    private val onCallPeriodsCollection get() = firestore.collection(OnCallPeriodsCollectionName)
    private val onCallAssignmentsCollection get() = firestore.collection(OnCallAssignmentsCollectionName)

    override suspend fun listOnCallPeriods(teamId: String): Result<List<OnCallPeriod>> = runCatching {
        withContext(Dispatchers.IO) {
            fetchOnCallPeriods(teamId)
        }
    }

    override suspend fun getActiveOnCallPeriod(teamId: String): Result<OnCallPeriod?> = runCatching {
        withContext(Dispatchers.IO) {
            fetchOnCallPeriods(teamId).firstOrNull { it.active }
        }
    }

    override suspend fun upsertOnCallPeriod(period: OnCallPeriod): Result<Unit> = runCatching {
        withContext(Dispatchers.IO) {
            onCallPeriodsCollection.document(period.periodId).set(period.toFirestoreMap()).awaitTask()
        }
    }

    override suspend fun listOnCallAssignments(
        teamId: String,
        periodId: String
    ): Result<List<OnCallAssignment>> = runCatching {
        withContext(Dispatchers.IO) {
            fetchOnCallAssignments(teamId)
                .filter { it.periodId == periodId }
                .sortedBy { it.startDateTime }
        }
    }

    override suspend fun upsertOnCallAssignment(assignment: OnCallAssignment): Result<Unit> = runCatching {
        withContext(Dispatchers.IO) {
            onCallAssignmentsCollection.document(assignment.onCallId).set(assignment.toFirestoreMap()).awaitTask()
        }
    }

    private suspend fun fetchOnCallPeriods(teamId: String): List<OnCallPeriod> {
        return onCallPeriodsCollection
            .whereEqualTo("teamId", teamId)
            .get()
            .awaitTask()
            .toOnCallPeriods()
            .sortedByDescending { it.startDate }
    }

    private suspend fun fetchOnCallAssignments(teamId: String): List<OnCallAssignment> {
        return onCallAssignmentsCollection
            .whereEqualTo("teamId", teamId)
            .get()
            .awaitTask()
            .toOnCallAssignments()
    }

    private fun QuerySnapshot.toOnCallPeriods(): List<OnCallPeriod> {
        return documents.mapNotNull { it.toOnCallPeriodOrNull() }
    }

    private fun QuerySnapshot.toOnCallAssignments(): List<OnCallAssignment> {
        return documents.mapNotNull { it.toOnCallAssignmentOrNull() }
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
        const val OnCallPeriodsCollectionName = "oncall_periods"
        const val OnCallAssignmentsCollectionName = "oncall_assignments"
    }
}
