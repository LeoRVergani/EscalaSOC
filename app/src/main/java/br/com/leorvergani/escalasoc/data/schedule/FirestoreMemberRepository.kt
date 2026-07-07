package br.com.leorvergani.escalasoc.data.schedule

import com.google.android.gms.tasks.Task
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.QuerySnapshot
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext

class FirestoreMemberRepository(
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
) : MemberRepository {
    private val collection get() = firestore.collection(CollectionName)

    override suspend fun listMembers(teamId: String): Result<List<Member>> = runCatching {
        withContext(Dispatchers.IO) {
            fetchMembers(teamId)
        }
    }

    override suspend fun listActiveMembers(teamId: String): Result<List<Member>> = runCatching {
        withContext(Dispatchers.IO) {
            fetchMembers(teamId).filter { it.active }
        }
    }

    override suspend fun getActiveMemberByEmail(email: String): Result<Member?> = runCatching {
        withContext(Dispatchers.IO) {
            val normalizedEmail = email.normalizedEmail()
            collection
                .whereEqualTo("email", normalizedEmail)
                .get()
                .awaitTask()
                .toMembers()
                .firstOrNull { it.active && it.email.normalizedEmailOrNull() == normalizedEmail }
                ?: collection
                    .get()
                    .awaitTask()
                    .toMembers()
                    .firstOrNull { it.active && it.email.normalizedEmailOrNull() == normalizedEmail }
        }
    }

    override suspend fun getMemberById(teamId: String, memberId: String): Result<Member?> = runCatching {
        withContext(Dispatchers.IO) {
            collection
                .document(memberId)
                .get()
                .awaitTask()
                .toMemberOrNull()
                ?.takeIf { it.teamId == teamId }
        }
    }

    override suspend fun upsertMember(member: Member): Result<Unit> = runCatching {
        withContext(Dispatchers.IO) {
            collection.document(member.memberId).set(member.toFirestoreMap()).awaitTask()
        }
    }

    private suspend fun fetchMembers(teamId: String): List<Member> {
        return collection
            .whereEqualTo("teamId", teamId)
            .get()
            .awaitTask()
            .toMembers()
            .sortedBy { it.displayName }
    }

    private fun QuerySnapshot.toMembers(): List<Member> {
        return documents.mapNotNull { it.toMemberOrNull() }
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
        const val CollectionName = "members"
    }
}

private fun String.normalizedEmail(): String = trim().lowercase()

private fun String?.normalizedEmailOrNull(): String? = this?.trim()?.lowercase()
