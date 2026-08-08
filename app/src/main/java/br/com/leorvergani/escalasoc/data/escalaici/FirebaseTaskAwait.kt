package br.com.leorvergani.escalasoc.data.escalaici

import com.google.android.gms.tasks.Task
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.suspendCancellableCoroutine

/** Mesmo padrão de `FirestoreTeamRepository.awaitTask()`, reaproveitado pelos repositórios novos deste pacote. */
internal suspend fun <T> Task<T>.awaitTask(): T {
    return suspendCancellableCoroutine { continuation ->
        addOnSuccessListener { result ->
            if (continuation.isActive) continuation.resume(result)
        }
        addOnFailureListener { exception ->
            if (continuation.isActive) continuation.resumeWithException(exception)
        }
        addOnCanceledListener {
            if (continuation.isActive) {
                continuation.resumeWithException(IllegalStateException("Operação Firebase cancelada."))
            }
        }
    }
}
