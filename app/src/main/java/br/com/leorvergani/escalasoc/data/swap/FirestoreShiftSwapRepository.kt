package br.com.leorvergani.escalasoc.data.swap

import com.google.android.gms.tasks.Task
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.QuerySnapshot
import java.time.Instant
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext

class FirestoreShiftSwapRepository(
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
) : ShiftSwapRepository {
    private val collection get() = firestore.collection(CollectionName)

    override suspend fun createRequest(request: ShiftSwapRequest): Result<ShiftSwapRequest> = runCatching {
        require(request.status == ShiftSwapStatus.PENDENTE_TECNICO_DESTINO) {
            "Solicitação nova deve iniciar como PENDENTE_TECNICO_DESTINO."
        }
        require(ShiftSwapStatus.RASCUNHO_LOCAL.canTransitionTo(request.status)) {
            "Transição inicial inválida para ${request.status}."
        }

        withContext(Dispatchers.IO) {
            val document = collection.document()
            val created = request.copy(id = document.id)
            document.set(created.toFirestoreMap()).awaitTask()
            created
        }
    }

    override suspend fun acceptByTarget(id: String): Result<ShiftSwapRequest> {
        return updateStatus(id, ShiftSwapStatus.AGUARDANDO_COORDENADOR) { current, now ->
            current.copy(
                status = ShiftSwapStatus.AGUARDANDO_COORDENADOR,
                updatedAt = now,
                targetRespondedAt = now
            )
        }
    }

    override suspend fun refuseByTarget(id: String): Result<ShiftSwapRequest> {
        return updateStatus(id, ShiftSwapStatus.RECUSADA_TECNICO_DESTINO) { current, now ->
            current.copy(
                status = ShiftSwapStatus.RECUSADA_TECNICO_DESTINO,
                updatedAt = now,
                targetRespondedAt = now
            )
        }
    }

    override suspend fun approveByCoordinator(
        id: String,
        coordinatorEmail: String,
        coordinatorName: String?
    ): Result<ShiftSwapRequest> {
        return updateStatus(id, ShiftSwapStatus.APROVADA_COORDENADOR) { current, now ->
            current.copy(
                status = ShiftSwapStatus.APROVADA_COORDENADOR,
                updatedAt = now,
                coordinatorEmail = coordinatorEmail,
                coordinatorName = coordinatorName,
                coordinatorRespondedAt = now
            )
        }
    }

    override suspend fun rejectByCoordinator(
        id: String,
        coordinatorEmail: String,
        coordinatorName: String?,
        rejectReason: String?
    ): Result<ShiftSwapRequest> {
        return updateStatus(id, ShiftSwapStatus.RECUSADA_COORDENADOR) { current, now ->
            current.copy(
                status = ShiftSwapStatus.RECUSADA_COORDENADOR,
                updatedAt = now,
                coordinatorEmail = coordinatorEmail,
                coordinatorName = coordinatorName,
                coordinatorRespondedAt = now,
                rejectReason = rejectReason
            )
        }
    }

    override suspend fun cancelByRequester(id: String): Result<ShiftSwapRequest> {
        return updateStatus(id, ShiftSwapStatus.CANCELADA_SOLICITANTE) { current, now ->
            current.copy(
                status = ShiftSwapStatus.CANCELADA_SOLICITANTE,
                updatedAt = now
            )
        }
    }

    override suspend fun listSentByEmail(email: String): Result<List<ShiftSwapRequest>> = runCatching {
        queryByField("requesterEmail", email)
    }

    override suspend fun listReceivedByEmail(email: String): Result<List<ShiftSwapRequest>> = runCatching {
        queryByField("targetEmail", email)
    }

    override suspend fun listAwaitingCoordinator(): Result<List<ShiftSwapRequest>> = runCatching {
        queryByField("status", ShiftSwapStatus.AGUARDANDO_COORDENADOR.name)
    }

    private suspend fun updateStatus(
        id: String,
        nextStatus: ShiftSwapStatus,
        buildUpdated: (ShiftSwapRequest, Instant) -> ShiftSwapRequest
    ): Result<ShiftSwapRequest> = runCatching {
        withContext(Dispatchers.IO) {
            firestore.runTransaction { transaction ->
                val document = collection.document(id)
                val snapshot = transaction.get(document)
                val current = snapshot.toShiftSwapRequestOrNull()
                    ?: error("Solicitação $id não encontrada ou inválida.")

                require(current.status.canTransitionTo(nextStatus)) {
                    "Transição inválida de ${current.status} para $nextStatus."
                }

                val updated = buildUpdated(current, Instant.now())
                transaction.set(document, updated.toFirestoreMap())
                updated
            }.awaitTask()
        }
    }

    private suspend fun queryByField(field: String, value: String): List<ShiftSwapRequest> {
        return withContext(Dispatchers.IO) {
            collection
                .whereEqualTo(field, value)
                .get()
                .awaitTask()
                .toShiftSwapRequests()
                .sortedByDescending { it.createdAt }
        }
    }

    private fun QuerySnapshot.toShiftSwapRequests(): List<ShiftSwapRequest> {
        return documents.mapNotNull { it.toShiftSwapRequestOrNull() }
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
        const val CollectionName = "shift_swap_requests"
    }
}
