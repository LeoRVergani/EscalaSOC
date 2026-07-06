package br.com.leorvergani.escalasoc.data.schedule

import com.google.android.gms.tasks.Task
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.QuerySnapshot
import java.time.Instant
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext

class FirestoreSourceFileRepository(
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
) : SourceFileRepository {
    private val collection get() = firestore.collection(CollectionName)

    override fun newSourceFileId(): String = collection.document().id

    override suspend fun listSourceFiles(teamId: String): Result<List<SourceFileRecord>> = runCatching {
        withContext(Dispatchers.IO) {
            fetchSourceFiles(teamId)
        }
    }

    override suspend fun getSourceFileById(
        teamId: String,
        sourceFileId: String
    ): Result<SourceFileRecord?> = runCatching {
        withContext(Dispatchers.IO) {
            collection
                .document(sourceFileId)
                .get()
                .awaitTask()
                .toSourceFileRecordOrNull()
                ?.takeIf { it.teamId == teamId }
        }
    }

    override suspend fun upsertSourceFile(record: SourceFileRecord): Result<Unit> = runCatching {
        withContext(Dispatchers.IO) {
            collection.document(record.sourceFileId).set(record.toFirestoreMap()).awaitTask()
        }
    }

    private suspend fun fetchSourceFiles(teamId: String): List<SourceFileRecord> {
        return collection
            .whereEqualTo("teamId", teamId)
            .get()
            .awaitTask()
            .toSourceFileRecords()
            .sortedByDescending { it.importedAt ?: Instant.EPOCH }
    }

    private fun QuerySnapshot.toSourceFileRecords(): List<SourceFileRecord> {
        return documents.mapNotNull { it.toSourceFileRecordOrNull() }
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
        const val CollectionName = "source_files"
    }
}
