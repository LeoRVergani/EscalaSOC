package br.com.leorvergani.escalasoc.data.schedule

import com.google.android.gms.tasks.Task
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.QuerySnapshot
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext

class FirestoreImportJobRepository(
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
) : ImportJobRepository {
    private val collection get() = firestore.collection(CollectionName)

    override fun newImportJobId(): String = collection.document().id

    override suspend fun listImportJobs(teamId: String): Result<List<ImportJob>> = runCatching {
        withContext(Dispatchers.IO) {
            fetchImportJobs(teamId)
        }
    }

    override suspend fun getImportJobById(teamId: String, jobId: String): Result<ImportJob?> = runCatching {
        withContext(Dispatchers.IO) {
            collection
                .document(jobId)
                .get()
                .awaitTask()
                .toImportJobOrNull()
                ?.takeIf { it.teamId == teamId }
        }
    }

    override suspend fun upsertImportJob(job: ImportJob): Result<Unit> = runCatching {
        withContext(Dispatchers.IO) {
            collection.document(job.jobId).set(job.toFirestoreMap()).awaitTask()
        }
    }

    private suspend fun fetchImportJobs(teamId: String): List<ImportJob> {
        return collection
            .whereEqualTo("teamId", teamId)
            .get()
            .awaitTask()
            .toImportJobs()
            .sortedByDescending { it.startedAt }
    }

    private fun QuerySnapshot.toImportJobs(): List<ImportJob> {
        return documents.mapNotNull { it.toImportJobOrNull() }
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
        const val CollectionName = "import_jobs"
    }
}
