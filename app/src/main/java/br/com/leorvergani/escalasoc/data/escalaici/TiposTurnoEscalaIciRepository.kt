package br.com.leorvergani.escalasoc.data.escalaici

import android.util.Log
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class TiposTurnoEscalaIciRepository(
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
) {
    /**
     * Porte de `listarCatalogo()` (`lib/firebase/readRepository.ts`,
     * Escala-ICI/main) — MESMO fallback duplo, que faltava aqui até a
     * revisão 7K-3E-R2 e era a causa raiz de Trocas/"Quem trabalha nesse
     * dia"/`codeAndLabel` falharem silenciosamente em staging real:
     *
     * 1. Documento sem campo `codigo` (formato antigo, onde o código só
     *    existe no ID do documento, ex.: `soc_M`) → cai para o sufixo do
     *    ID (`id.substringAfterLast("_")`), nunca descarta o documento.
     * 2. Consulta sem NENHUM documento para a equipe → cai para
     *    [CatalogoSoc], igual `CATALOGO_SOC` no original.
     *
     * Antes desta correção, `getString("codigo") ?: return null` descartava
     * TODO documento sem o campo `codigo`, produzindo um catálogo vazio sem
     * erro nenhum — invisível em Hoje/Escala porque
     * [EscalaIciScheduleMapper] resolve `ShiftType` por um switch fixo de
     * código (não depende do catálogo para os turnos padrão), mas fatal
     * para Trocas (elegibilidade depende só de `catalogo[codigo].categoria`)
     * e para `codeAndLabel`/"Quem trabalha nesse dia" (descrição cai para o
     * próprio código quando o catálogo não resolve nada).
     */
    suspend fun listCatalogo(equipeId: String): Result<Map<String, TipoTurnoEscalaIci>> = runCatching {
        withContext(Dispatchers.IO) {
            val documentos = firestore.collection(CollectionName)
                .whereEqualTo("equipeId", equipeId)
                .get()
                .awaitTask()
                .documents

            if (documentos.isEmpty()) {
                Log.d(LogTag, "listCatalogo: nenhum documento tiposTurno para equipeId=$equipeId, usando CatalogoSoc")
                return@withContext CatalogoSoc
            }

            val catalogo = documentos.mapNotNull { it.toTipoTurnoOrNull() }.associateBy { it.codigo }
            Log.d(
                LogTag,
                "listCatalogo: equipeId=$equipeId documentos=${documentos.size} códigosResolvidos=${catalogo.keys.sorted()}"
            )
            catalogo
        }
    }

    private fun DocumentSnapshot.toTipoTurnoOrNull(): TipoTurnoEscalaIci? {
        val codigo = resolverCodigoTipoTurno(getString("codigo"), id) ?: return null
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
        const val LogTag = "EscalaIciCatalogo"
    }
}

/**
 * Espelha o fallback de `listarCatalogo()` (`lib/firebase/readRepository.ts`,
 * Escala-ICI/main): `dados.codigo ?? snapshot.id.split('_').at(-1) ?? ''`.
 * Função pura (sem `DocumentSnapshot`) para ficar testável isoladamente —
 * era exatamente essa ausência de fallback que zerava o catálogo inteiro em
 * staging real (revisão 7K-3E-R2, seção 2).
 */
fun resolverCodigoTipoTurno(campoCodigo: String?, documentId: String): String? {
    return campoCodigo ?: documentId.substringAfterLast("_").takeIf { it.isNotBlank() }
}
