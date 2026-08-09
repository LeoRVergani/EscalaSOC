package br.com.leorvergani.escalasoc.data.escalaici

import android.util.Log
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

const val StatusPublicada = "PUBLICADA"

/**
 * Resolve a `turnosMes` PUBLICADA vigente para hoje, sem o usuário escolher
 * competência — porte da estratégia de duas etapas de
 * `FirestoreCurrentScheduleResolver` (EscalaICI-KMP-Lab, FASE 15, validada):
 * 1. GET direto pelo ID determinístico (evita query no caso comum);
 * 2. se não bater exatamente o período de hoje, query só com igualdades
 *    (`login`/`equipeId`/`status`), sem precisar de índice composto novo.
 */
class TurnosMesEscalaIciRepository(
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
) {
    suspend fun resolveEscalaAtual(login: String, equipeId: String, hojeIso: String): Result<TurnoMesEscalaIci?> = runCatching {
        withContext(Dispatchers.IO) {
            val operacional = Jornada.competenciaOperacional(hojeIso)

            val viaId = publicadaPorId(equipeId, login, operacional)
            if (viaId != null && viaId.periodoInicio <= hojeIso && hojeIso <= viaId.periodoFim) {
                return@withContext viaId
            }

            val candidatas = publicadasDoUsuario(login, equipeId)
            val todas = if (viaId != null) (candidatas + viaId).distinctBy { it.competencia } else candidatas
            Jornada.selecionarEscalaPorData(todas, hojeIso)
        }
    }

    private suspend fun publicadaPorId(equipeId: String, login: String, competencia: String): TurnoMesEscalaIci? {
        val docId = "${equipeId}_${login}_$competencia"
        val document = try {
            firestore.collection(CollectionName).document(docId).get().awaitTask()
        } catch (e: FirebaseFirestoreException) {
            // PERMISSION_DENIED aqui é esperado quando o ID adivinhado não existe
            // (Rules negam antes de confirmar existência) — não é erro fatal,
            // a query em publicadasDoUsuario() decide se é de fato permissão negada.
            Log.d(LogTag, "Documento $docId indisponível pelo caminho rápido: ${e.code}")
            return null
        }
        val turnoMes = document.toTurnoMesOrNull() ?: return null
        return turnoMes.takeIf { it.status == StatusPublicada }
    }

    /**
     * Todas as `turnosMes` PUBLICADA da equipe numa competência — porte de
     * `carregarEscalasEquipe(equipeId, competencia, somentePublicadas=true)`
     * (`lib/firebase/readRepository.ts`, Escala-ICI/main). Base de "Equipe"/
     * "Quem trabalha nesse dia" (FASE 7K-3E) e da validação de elegibilidade
     * do assistente de Trocas.
     */
    suspend fun listarEscalasEquipe(equipeId: String, competencia: String): Result<List<TurnoMesEscalaIci>> = runCatching {
        withContext(Dispatchers.IO) {
            firestore.collection(CollectionName)
                .whereEqualTo("equipeId", equipeId)
                .whereEqualTo("competencia", competencia)
                .whereEqualTo("status", StatusPublicada)
                .get()
                .awaitTask()
                .documents
                .mapNotNull { it.toTurnoMesOrNull() }
        }
    }

    /** Busca direta por ID de documento (`equipeId_login_competencia`) — usada para reler os dois lados de uma troca antes de calcular alertas hipotéticos. */
    suspend fun buscarPorId(docId: String): Result<TurnoMesEscalaIci?> = runCatching {
        withContext(Dispatchers.IO) {
            firestore.collection(CollectionName).document(docId).get().awaitTask().toTurnoMesOrNull()
        }
    }

    private suspend fun publicadasDoUsuario(login: String, equipeId: String): List<TurnoMesEscalaIci> {
        return firestore.collection(CollectionName)
            .whereEqualTo("login", login)
            .whereEqualTo("equipeId", equipeId)
            .whereEqualTo("status", StatusPublicada)
            .get()
            .awaitTask()
            .documents
            .mapNotNull { it.toTurnoMesOrNull() }
    }

    private fun DocumentSnapshot.toTurnoMesOrNull(): TurnoMesEscalaIci? {
        if (!exists()) return null
        val login = getString("login") ?: return null
        val equipeId = getString("equipeId") ?: return null
        val competencia = getString("competencia") ?: return null
        val periodoInicio = getString("periodoInicio") ?: return null
        val periodoFim = getString("periodoFim") ?: return null
        val status = getString("status") ?: return null
        @Suppress("UNCHECKED_CAST")
        val diasRaw = get("dias") as? Map<String, Map<String, Any?>> ?: emptyMap()
        val dias = diasRaw.mapValues { (_, dia) -> dia.toDiaEscalaIci() }
        return TurnoMesEscalaIci(
            login = login,
            equipeId = equipeId,
            competencia = competencia,
            periodoInicio = periodoInicio,
            periodoFim = periodoFim,
            status = status,
            dias = dias
        )
    }

    private fun Map<String, Any?>.toDiaEscalaIci(): DiaEscalaIci = DiaEscalaIci(
        codigo = this["c"] as? String ?: "",
        horaInicio = this["i"] as? String,
        horaFim = this["f"] as? String,
        minutos = (this["m"] as? Number)?.toInt(),
        viraDia = this["vd"] as? Boolean
    )

    private companion object {
        const val CollectionName = "turnosMes"
        const val LogTag = "EscalaIciSchedule"
    }
}

/** `hoje` no formato ISO usado pelo contrato Escala-ICI (`YYYY-MM-DD`). */
fun hojeIso(): String = LocalDate.now().toString()
