package br.com.leorvergani.escalasoc.data.escalaici

import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class UsuarioEscalaIciRepository(
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
) {
    suspend fun getUsuario(login: String): Result<UsuarioEscalaIci?> = runCatching {
        withContext(Dispatchers.IO) {
            firestore.collection(CollectionName)
                .document(login)
                .get()
                .awaitTask()
                .toUsuarioOrNull()
        }
    }

    /** Todos os usuários cadastrados na equipe — base de "Equipe"/"Quem trabalha nesse dia" e do passo 2 do assistente de Trocas. */
    suspend fun listarUsuarios(equipeId: String): Result<List<UsuarioEscalaIci>> = runCatching {
        withContext(Dispatchers.IO) {
            firestore.collection(CollectionName)
                .whereEqualTo("equipeId", equipeId)
                .get()
                .awaitTask()
                .documents
                .mapNotNull { it.toUsuarioOrNull() }
        }
    }

    private fun DocumentSnapshot.toUsuarioOrNull(): UsuarioEscalaIci? {
        if (!exists()) return null
        val login = getString("login") ?: id
        val equipeId = getString("equipeId") ?: return null
        return UsuarioEscalaIci(
            login = login,
            // Login como fallback do nome amigável — único ponto de resolução
            // (revisão 7K-3E-R2.1, seção 22): todo consumidor de `.nome` a
            // partir daqui (equipe, Trocas, Perfil) já recebe algo exibível,
            // mesmo quando `usuarios/{login}.nome` está vazio no Firestore.
            nome = getString("nome")?.takeIf { it.isNotBlank() } ?: login,
            email = getString("email").orEmpty(),
            cargo = getString("cargo").orEmpty(),
            equipeId = equipeId,
            nivelHierarquico = getLong("nivelHierarquico")?.toInt() ?: Int.MAX_VALUE,
            turnoPadrao = getString("turnoPadrao").orEmpty(),
            ativo = getBoolean("ativo") ?: false,
            perfil = getString("perfil"),
            escopo = getString("escopo")
        )
    }

    private companion object {
        const val CollectionName = "usuarios"
    }
}
