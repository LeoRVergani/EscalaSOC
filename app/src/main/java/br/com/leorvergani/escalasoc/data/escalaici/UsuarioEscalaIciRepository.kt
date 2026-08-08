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

    private fun DocumentSnapshot.toUsuarioOrNull(): UsuarioEscalaIci? {
        if (!exists()) return null
        val login = getString("login") ?: id
        val equipeId = getString("equipeId") ?: return null
        return UsuarioEscalaIci(
            login = login,
            nome = getString("nome").orEmpty(),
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
