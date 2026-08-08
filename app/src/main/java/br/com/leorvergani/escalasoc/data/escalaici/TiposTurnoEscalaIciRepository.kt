package br.com.leorvergani.escalasoc.data.escalaici

import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class TiposTurnoEscalaIciRepository(
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
) {
    suspend fun listCatalogo(equipeId: String): Result<Map<String, TipoTurnoEscalaIci>> = runCatching {
        withContext(Dispatchers.IO) {
            firestore.collection(CollectionName)
                .whereEqualTo("equipeId", equipeId)
                .get()
                .awaitTask()
                .documents
                .mapNotNull { it.toTipoTurnoOrNull() }
                .associateBy { it.codigo }
        }
    }

    private fun DocumentSnapshot.toTipoTurnoOrNull(): TipoTurnoEscalaIci? {
        val codigo = getString("codigo") ?: return null
        return TipoTurnoEscalaIci(
            codigo = codigo,
            descricao = getString("descricao") ?: codigo,
            categoria = getString("categoria").orEmpty(),
            horaInicio = getString("horaInicio"),
            horaFim = getString("horaFim"),
            duracaoMinutos = getLong("duracaoMinutos")?.toInt() ?: 0,
            viraDia = getBoolean("viraDia") ?: false,
            contaComoPlantao = getBoolean("contaComoPlantao") ?: false
        )
    }

    private companion object {
        const val CollectionName = "tiposTurno"
    }
}
