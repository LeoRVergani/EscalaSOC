package br.com.leorvergani.escalasoc.data.team

import com.google.android.gms.tasks.Task
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.QuerySnapshot
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext

class FirestoreTeamRepository(
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
) : TeamRepository {
    private val collection get() = firestore.collection(CollectionName)

    override suspend fun listActiveTeams(): Result<List<TeamConfig>> = runCatching {
        withContext(Dispatchers.IO) {
            fetchActiveTeams()
        }
    }

    override suspend fun getTeamById(teamId: String): Result<TeamConfig?> = runCatching {
        withContext(Dispatchers.IO) {
            collection
                .document(teamId)
                .get()
                .awaitTask()
                .toTeamConfigOrNull()
        }
    }

    override suspend fun createTeam(team: TeamConfig): Result<TeamConfig> = runCatching {
        withContext(Dispatchers.IO) {
            collection.document(team.teamId).set(team.toFirestoreMap()).awaitTask()
            team
        }
    }

    override suspend fun updateTeam(team: TeamConfig): Result<TeamConfig> = runCatching {
        withContext(Dispatchers.IO) {
            collection.document(team.teamId).set(team.toFirestoreMap()).awaitTask()
            team
        }
    }

    override suspend fun isApproverOfAnyActiveTeam(email: String): Result<Boolean> = runCatching {
        withContext(Dispatchers.IO) {
            fetchActiveTeams().any { it.hasApprover(email) }
        }
    }

    override suspend fun listTeamsWhereApprover(email: String): Result<List<TeamConfig>> = runCatching {
        withContext(Dispatchers.IO) {
            fetchActiveTeams().filter { it.hasApprover(email) }
        }
    }

    override suspend fun isAdminOfAnyTeam(email: String): Result<Boolean> = runCatching {
        withContext(Dispatchers.IO) {
            fetchAllTeams().any { it.hasAdmin(email) }
        }
    }

    override suspend fun listTeamsWhereAdmin(email: String): Result<List<TeamConfig>> = runCatching {
        withContext(Dispatchers.IO) {
            fetchAllTeams().filter { it.hasAdmin(email) }
        }
    }

    private suspend fun fetchActiveTeams(): List<TeamConfig> {
        return collection
            .whereEqualTo("active", true)
            .get()
            .awaitTask()
            .toTeamConfigs()
            .sortedBy { it.teamName }
    }

    private suspend fun fetchAllTeams(): List<TeamConfig> {
        return collection
            .get()
            .awaitTask()
            .toTeamConfigs()
            .sortedBy { it.teamName }
    }

    private fun QuerySnapshot.toTeamConfigs(): List<TeamConfig> {
        return documents.mapNotNull { it.toTeamConfigOrNull() }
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
        const val CollectionName = "teams"
    }
}
