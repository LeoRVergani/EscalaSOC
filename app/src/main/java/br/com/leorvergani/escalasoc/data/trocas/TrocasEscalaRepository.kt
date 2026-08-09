package br.com.leorvergani.escalasoc.data.trocas

import android.util.Log
import br.com.leorvergani.escalasoc.data.escalaici.DiaEscalaIci
import br.com.leorvergani.escalasoc.data.escalaici.TipoTurnoEscalaIci
import br.com.leorvergani.escalasoc.data.escalaici.TurnoMesEscalaIci
import br.com.leorvergani.escalasoc.data.escalaici.awaitTask
import br.com.leorvergani.escalasoc.data.escalaici.calcularTotais
import br.com.leorvergani.escalasoc.data.escalaici.toWireMap
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Porte de `lib/firebase/trocasRepository.ts` (Escala-ICI/main) para o SDK
 * Android — MESMAS coleções (`trocasEscala`, `notificacoesTroca`), MESMOS
 * nomes de campo, MESMA estratégia de leitura (duas queries por papel em vez
 * de uma consulta `or()`, ver [observarTrocasDoUsuario]) e MESMA regra de
 * escrita (`runTransaction` só na aprovação do gestor). Android e PWA
 * precisam ver os mesmos documentos (FASE 7K-3E, seção 20) — por isso nenhum
 * nome de coleção/campo é inventado aqui.
 */
class TrocasEscalaRepository(
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
) {
    // --- Leitura em tempo real ---

    /**
     * Duas queries (uma por papel) em vez de uma consulta `or()`: cada uma
     * usa um dos índices compostos de `firestore.indexes.json`
     * (`equipeId+competencia+solicitanteLogin` / `...+destinatarioLogin`) —
     * mesma razão documentada em `trocasRepository.ts`: a resposta do colega
     * precisa aparecer sem o usuário precisar puxar para atualizar.
     */
    fun observarTrocasDoUsuario(
        equipeId: String,
        competencia: String,
        login: String,
        aoAtualizar: (List<SolicitacaoTroca>) -> Unit,
        aoFalhar: (Throwable) -> Unit
    ): ListenerRegistration {
        var comoSolicitante: List<SolicitacaoTroca> = emptyList()
        var comoDestinatario: List<SolicitacaoTroca> = emptyList()

        fun emitir() {
            val porId = LinkedHashMap<String, SolicitacaoTroca>()
            (comoSolicitante + comoDestinatario).forEach { porId[it.trocaId] = it }
            aoAtualizar(porId.values.sortedByDescending { it.atualizadoEm })
        }

        val registroSolicitante = firestore.collection(CollectionTrocas)
            .whereEqualTo("equipeId", equipeId)
            .whereEqualTo("competencia", competencia)
            .whereEqualTo("solicitanteLogin", login)
            .addSnapshotListener { snapshot, erro ->
                if (erro != null) {
                    aoFalhar(erro)
                    return@addSnapshotListener
                }
                comoSolicitante = snapshot?.documents.orEmpty().mapNotNull { it.toSolicitacaoTrocaOrNull() }
                emitir()
            }
        val registroDestinatario = firestore.collection(CollectionTrocas)
            .whereEqualTo("equipeId", equipeId)
            .whereEqualTo("competencia", competencia)
            .whereEqualTo("destinatarioLogin", login)
            .addSnapshotListener { snapshot, erro ->
                if (erro != null) {
                    aoFalhar(erro)
                    return@addSnapshotListener
                }
                comoDestinatario = snapshot?.documents.orEmpty().mapNotNull { it.toSolicitacaoTrocaOrNull() }
                emitir()
            }

        return ListenerRegistration {
            registroSolicitante.remove()
            registroDestinatario.remove()
        }
    }

    /** Traz todos os status da competência da equipe; a UI filtra por aba localmente (mesmo padrão do Dashboard). */
    fun observarTrocasDoGestor(
        equipeId: String,
        competencia: String,
        aoAtualizar: (List<SolicitacaoTroca>) -> Unit,
        aoFalhar: (Throwable) -> Unit
    ): ListenerRegistration {
        return firestore.collection(CollectionTrocas)
            .whereEqualTo("equipeId", equipeId)
            .whereEqualTo("competencia", competencia)
            .addSnapshotListener { snapshot, erro ->
                if (erro != null) {
                    aoFalhar(erro)
                    return@addSnapshotListener
                }
                aoAtualizar(snapshot?.documents.orEmpty().mapNotNull { it.toSolicitacaoTrocaOrNull() })
            }
    }

    fun observarNotificacoes(
        login: String,
        aoAtualizar: (List<NotificacaoTroca>) -> Unit,
        aoFalhar: (Throwable) -> Unit
    ): ListenerRegistration {
        return firestore.collection(CollectionNotificacoes)
            .whereEqualTo("destinatarioLogin", login)
            .addSnapshotListener { snapshot, erro ->
                if (erro != null) {
                    aoFalhar(erro)
                    return@addSnapshotListener
                }
                val notificacoes = snapshot?.documents.orEmpty()
                    .mapNotNull { it.toNotificacaoTrocaOrNull() }
                    .sortedByDescending { it.criadoEm }
                aoAtualizar(notificacoes)
            }
    }

    suspend fun buscarTroca(trocaId: String): Result<SolicitacaoTroca?> = runCatching {
        withContext(Dispatchers.IO) {
            firestore.collection(CollectionTrocas).document(trocaId).get().awaitTask().toSolicitacaoTrocaOrNull()
        }
    }

    suspend fun marcarNotificacaoComoLida(notificacaoId: String): Result<Unit> = runCatching {
        withContext(Dispatchers.IO) {
            firestore.collection(CollectionNotificacoes).document(notificacaoId)
                .update("lidaEm", nowIso())
                .awaitTask()
            Unit
        }
    }

    // --- Escrita ---

    data class Colaborador(val login: String, val nome: String, val ativo: Boolean)

    data class EntradaCriarSolicitacao(
        val equipeId: String,
        val competencia: String,
        val data: String,
        val solicitante: Colaborador,
        val destinatario: Colaborador,
        val mensagem: String,
        val catalogo: Map<String, TipoTurnoEscalaIci>
    )

    suspend fun criarSolicitacao(entrada: EntradaCriarSolicitacao): Result<String> = runCatching {
        withContext(Dispatchers.IO) {
            val (equipeId, competencia, data, solicitante, destinatario, mensagem, catalogo) = entrada

            val docSolicitanteId = idDocumentoTurnosMes(equipeId, solicitante.login, competencia)
            val docDestinatarioId = idDocumentoTurnosMes(equipeId, destinatario.login, competencia)
            val snapshotSolicitante = firestore.collection(CollectionTurnosMes).document(docSolicitanteId).get().awaitTask()
            val snapshotDestinatario = firestore.collection(CollectionTurnosMes).document(docDestinatarioId).get().awaitTask()
            if (!snapshotSolicitante.exists() || !snapshotDestinatario.exists()) {
                error("Escala publicada não encontrada para um dos colaboradores.")
            }
            val diasSolicitante = snapshotSolicitante.toDiasMap()
            val diasDestinatario = snapshotDestinatario.toDiasMap()
            val diaSolicitante = diasSolicitante[data]
            val diaDestinatario = diasDestinatario[data]

            val erros = validarNovaSolicitacaoTroca(
                ContextoValidacaoNovaTroca(
                    solicitanteLogin = solicitante.login,
                    destinatarioLogin = destinatario.login,
                    solicitanteAtivo = solicitante.ativo,
                    destinatarioAtivo = destinatario.ativo,
                    diaSolicitante = diaSolicitante,
                    diaDestinatario = diaDestinatario
                )
            )
            if (erros.isNotEmpty()) error(erros.joinToString(" "))

            // Checagem best-effort de duplicidade (mesma ressalva do original:
            // não substitui uma trava atômica no servidor, só reduz o caso comum).
            val existentes = firestore.collection(CollectionTrocas)
                .whereEqualTo("equipeId", equipeId)
                .whereEqualTo("competencia", competencia)
                .whereEqualTo("solicitanteLogin", solicitante.login)
                .get()
                .awaitTask()
            val duplicada = existentes.documents
                .mapNotNull { it.toSolicitacaoTrocaOrNull() }
                .any { it.data == data && statusEhAtivo(it.status) }
            if (duplicada) error("Você já tem uma solicitação em andamento para esse dia.")

            // Defesa em profundidade nº 1 (revisão 7K-3E-R2.1, seção 18): a
            // elegibilidade real (categoria/6x1/11h/data) já foi checada no
            // Passo 2 do assistente com os dados carregados na abertura da
            // tela — reavalia aqui, com o snapshot Firestore lido agora, antes
            // de gravar. Mesma função usada no Passo 2 e nas defesas de
            // Aceite/Aprovação — nenhum segundo algoritmo.
            val turnoMesSolicitante = snapshotSolicitante.toTurnoMesEscalaIciOrNull()
                ?: error("Escala publicada não encontrada para o solicitante.")
            val turnoMesDestinatario = snapshotDestinatario.toTurnoMesEscalaIciOrNull()
                ?: error("Escala publicada não encontrada para o destinatário.")
            val elegibilidade = avaliarElegibilidadeTroca(
                referencia = referenciaAgora(),
                data = data,
                turnosMesSolicitante = turnoMesSolicitante,
                turnosMesDestinatario = turnoMesDestinatario,
                catalogo = catalogo,
                existeSolicitacaoAtiva = duplicada
            )
            if (elegibilidade is ElegibilidadeTroca.Inelegivel) {
                error(mensagemInelegibilidade(elegibilidade.motivos, "Esta troca não está mais disponível porque a escala foi alterada."))
            }

            val jornadaSolicitante = horarioDoDia(diaSolicitante, catalogo)
            val jornadaDestinatario = horarioDoDia(diaDestinatario, catalogo)
            val trocaId = UUID.randomUUID().toString()
            val agora = nowIso()

            val troca = SolicitacaoTroca(
                trocaId = trocaId,
                equipeId = equipeId,
                competencia = competencia,
                solicitanteLogin = solicitante.login,
                solicitanteNome = solicitante.nome,
                destinatarioLogin = destinatario.login,
                destinatarioNome = destinatario.nome,
                data = data,
                turnoSolicitanteAntes = jornadaSolicitante.first,
                horarioSolicitanteAntes = jornadaSolicitante.second,
                turnoDestinatarioAntes = jornadaDestinatario.first,
                horarioDestinatarioAntes = jornadaDestinatario.second,
                status = StatusTroca.PENDENTE_USUARIO,
                mensagemSolicitante = mensagem.trim().takeIf { it.isNotBlank() },
                motivoRecusa = null,
                criadoEm = agora,
                atualizadoEm = agora,
                respondidoEm = null,
                aprovadoEm = null,
                publicadoEm = null,
                gestorLogin = null,
                gestorNome = null,
                historico = listOf(
                    EventoHistoricoTroca(
                        tipo = "SOLICITACAO_CRIADA",
                        porLogin = solicitante.login,
                        porNome = solicitante.nome,
                        porPerfil = AtorTroca.SOLICITANTE,
                        em = agora,
                        descricao = "Solicitação criada"
                    )
                ),
                snapshotValidacao = SnapshotValidacaoTroca(
                    solicitanteDocId = docSolicitanteId,
                    destinatarioDocId = docDestinatarioId,
                    turnoSolicitanteOriginal = jornadaSolicitante.first,
                    turnoDestinatarioOriginal = jornadaDestinatario.first
                )
            )

            val notificacao = criarNotificacao(
                destinatarioLogin = destinatario.login,
                equipeId = equipeId,
                tipo = TipoNotificacaoTroca.TROCA_SOLICITADA,
                titulo = "Nova solicitação de troca",
                mensagem = "${solicitante.nome} quer trocar o turno do dia $data com você.",
                trocaId = trocaId,
                criadoPorLogin = solicitante.login,
                em = agora
            )

            val batch = firestore.batch()
            batch.set(firestore.collection(CollectionTrocas).document(trocaId), troca.toWireMap())
            notificacao?.let { batch.set(firestore.collection(CollectionNotificacoes).document(it.id), it.toWireMap()) }
            try {
                batch.commit().awaitTask()
            } catch (falha: Exception) {
                logOperacao("criarSolicitacao", falha, trocaId = trocaId, equipeId = equipeId)
                throw falha
            }
            trocaId
        }
    }

    suspend fun cancelarSolicitacao(trocaId: String, solicitante: Colaborador): Result<Unit> = runCatching {
        withContext(Dispatchers.IO) {
            val snapshot = firestore.collection(CollectionTrocas).document(trocaId).get().awaitTask()
            val troca = snapshot.toSolicitacaoTrocaOrNull() ?: error("Solicitação de troca não encontrada.")
            if (troca.solicitanteLogin != solicitante.login) error("Só quem solicitou a troca pode cancelá-la.")
            if (!transicaoPermitida(troca.status, StatusTroca.CANCELADA_SOLICITANTE)) {
                error("Transição de ${troca.status} para CANCELADA_SOLICITANTE não é permitida.")
            }

            val agora = nowIso()
            val novoHistorico = troca.historico + EventoHistoricoTroca(
                tipo = "CANCELADA_SOLICITANTE",
                porLogin = solicitante.login,
                porNome = solicitante.nome,
                porPerfil = AtorTroca.SOLICITANTE,
                em = agora,
                descricao = "Cancelada pelo solicitante"
            )
            val notificacao = criarNotificacao(
                destinatarioLogin = troca.destinatarioLogin,
                equipeId = troca.equipeId,
                tipo = TipoNotificacaoTroca.TROCA_CANCELADA,
                titulo = "Solicitação de troca cancelada",
                mensagem = "${solicitante.nome} cancelou a solicitação de troca do dia ${troca.data}.",
                trocaId = trocaId,
                criadoPorLogin = solicitante.login,
                em = agora
            )

            val batch = firestore.batch()
            batch.update(
                firestore.collection(CollectionTrocas).document(trocaId),
                mapOf(
                    "status" to StatusTroca.CANCELADA_SOLICITANTE.wireValue,
                    "atualizadoEm" to agora,
                    "historico" to novoHistorico.map { it.toWireMap() }
                )
            )
            notificacao?.let { batch.set(firestore.collection(CollectionNotificacoes).document(it.id), it.toWireMap()) }
            try {
                batch.commit().awaitTask()
            } catch (falha: Exception) {
                logOperacao("cancelarSolicitacao", falha, trocaId = trocaId, equipeId = troca.equipeId)
                throw falha
            }
        }
    }

    suspend fun responderSolicitacao(
        trocaId: String,
        destinatario: Colaborador,
        aceitar: Boolean,
        motivoRecusa: String? = null,
        catalogo: Map<String, TipoTurnoEscalaIci> = emptyMap()
    ): Result<Unit> = runCatching {
        withContext(Dispatchers.IO) {
            val snapshot = firestore.collection(CollectionTrocas).document(trocaId).get().awaitTask()
            val troca = snapshot.toSolicitacaoTrocaOrNull() ?: error("Solicitação de troca não encontrada.")
            if (troca.destinatarioLogin != destinatario.login) error("Só o colega convidado pode responder esta troca.")
            val novoStatus = if (aceitar) StatusTroca.PENDENTE_GESTOR else StatusTroca.RECUSADA_USUARIO
            if (!transicaoPermitida(troca.status, novoStatus)) {
                error("Transição de ${troca.status} para $novoStatus não é permitida.")
            }

            // Defesa em profundidade nº 2 (revisão 7K-3E-R2.1, seção 19): só
            // faz sentido revalidar 6x1/11h no aceite (a recusa não muda nada
            // na escala). Usa o mesmo `snapshotValidacao` já gravado na
            // criação para achar os dois documentos `turnosMes` atuais.
            if (aceitar) {
                val snapshotSolicitante = firestore.collection(CollectionTurnosMes).document(troca.snapshotValidacao.solicitanteDocId).get().awaitTask()
                val snapshotDestinatario = firestore.collection(CollectionTurnosMes).document(troca.snapshotValidacao.destinatarioDocId).get().awaitTask()
                val turnoMesSolicitante = snapshotSolicitante.toTurnoMesEscalaIciOrNull()
                    ?: error("Escala publicada não encontrada para o solicitante.")
                val turnoMesDestinatario = snapshotDestinatario.toTurnoMesEscalaIciOrNull()
                    ?: error("Escala publicada não encontrada para o destinatário.")
                val elegibilidade = avaliarElegibilidadeTroca(
                    referencia = referenciaAgora(),
                    data = troca.data,
                    turnosMesSolicitante = turnoMesSolicitante,
                    turnosMesDestinatario = turnoMesDestinatario,
                    catalogo = catalogo
                )
                if (elegibilidade is ElegibilidadeTroca.Inelegivel) {
                    error(mensagemInelegibilidade(elegibilidade.motivos, "Esta troca não pode mais ser aceita porque as escalas foram alteradas e o resultado deixaria de atender às regras de jornada."))
                }
            }

            val agora = nowIso()
            val motivoFinal = if (aceitar) null else (motivoRecusa?.trim()?.takeIf { it.isNotBlank() } ?: "Recusada pelo colega.")
            val novoHistorico = troca.historico + EventoHistoricoTroca(
                tipo = if (aceitar) "ACEITE_DESTINATARIO" else "RECUSA_DESTINATARIO",
                porLogin = destinatario.login,
                porNome = destinatario.nome,
                porPerfil = AtorTroca.DESTINATARIO,
                em = agora,
                descricao = if (aceitar) "Aceite do colega — encaminhada para o gestor" else "Recusada pelo colega${motivoFinal?.let { ": $it" } ?: ""}"
            )
            val notificacao = criarNotificacao(
                destinatarioLogin = troca.solicitanteLogin,
                equipeId = troca.equipeId,
                tipo = if (aceitar) TipoNotificacaoTroca.TROCA_ACEITA_AGUARDANDO_GESTOR else TipoNotificacaoTroca.TROCA_RECUSADA_USUARIO,
                titulo = if (aceitar) "Troca aceita, aguardando o gestor" else "Troca recusada pelo colega",
                mensagem = if (aceitar) {
                    "${destinatario.nome} aceitou a troca do dia ${troca.data}. Agora o gestor precisa aprovar."
                } else {
                    "${destinatario.nome} recusou a troca do dia ${troca.data}."
                },
                trocaId = trocaId,
                criadoPorLogin = destinatario.login,
                em = agora
            )

            val batch = firestore.batch()
            batch.update(
                firestore.collection(CollectionTrocas).document(trocaId),
                mapOf(
                    "status" to novoStatus.wireValue,
                    "atualizadoEm" to agora,
                    "respondidoEm" to agora,
                    "motivoRecusa" to motivoFinal,
                    "historico" to novoHistorico.map { it.toWireMap() }
                )
            )
            notificacao?.let { batch.set(firestore.collection(CollectionNotificacoes).document(it.id), it.toWireMap()) }
            try {
                batch.commit().awaitTask()
            } catch (falha: Exception) {
                logOperacao("responderSolicitacao", falha, trocaId = trocaId, equipeId = troca.equipeId)
                throw falha
            }
        }
    }

    suspend fun gestorRecusar(trocaId: String, gestor: Colaborador, motivo: String): Result<Unit> = runCatching {
        withContext(Dispatchers.IO) {
            val snapshot = firestore.collection(CollectionTrocas).document(trocaId).get().awaitTask()
            val troca = snapshot.toSolicitacaoTrocaOrNull() ?: error("Solicitação de troca não encontrada.")
            if (!transicaoPermitida(troca.status, StatusTroca.RECUSADA_GESTOR)) {
                error("Transição de ${troca.status} para RECUSADA_GESTOR não é permitida.")
            }

            val agora = nowIso()
            val motivoFinal = motivo.trim().takeIf { it.isNotBlank() } ?: "Recusada pelo gestor."
            val novoHistorico = troca.historico + EventoHistoricoTroca(
                tipo = "RECUSA_GESTOR",
                porLogin = gestor.login,
                porNome = gestor.nome,
                porPerfil = AtorTroca.GESTOR,
                em = agora,
                descricao = "Recusada pelo gestor: $motivoFinal"
            )

            val batch = firestore.batch()
            batch.update(
                firestore.collection(CollectionTrocas).document(trocaId),
                mapOf(
                    "status" to StatusTroca.RECUSADA_GESTOR.wireValue,
                    "atualizadoEm" to agora,
                    "motivoRecusa" to motivoFinal,
                    "gestorLogin" to gestor.login,
                    "gestorNome" to gestor.nome,
                    "historico" to novoHistorico.map { it.toWireMap() }
                )
            )
            listOf(troca.solicitanteLogin, troca.destinatarioLogin).forEach { destinatarioLogin ->
                criarNotificacao(
                    destinatarioLogin = destinatarioLogin,
                    equipeId = troca.equipeId,
                    tipo = TipoNotificacaoTroca.TROCA_RECUSADA_GESTOR,
                    titulo = "Troca recusada pelo gestor",
                    mensagem = "O gestor recusou a troca do dia ${troca.data}: $motivoFinal",
                    trocaId = trocaId,
                    criadoPorLogin = gestor.login,
                    em = agora
                )?.let { batch.set(firestore.collection(CollectionNotificacoes).document(it.id), it.toWireMap()) }
            }
            try {
                batch.commit().awaitTask()
            } catch (falha: Exception) {
                logOperacao("gestorRecusar", falha, trocaId = trocaId, equipeId = troca.equipeId)
                throw falha
            }
        }
    }

    /**
     * Único ponto do repositório que usa uma transação Firestore em vez de
     * batch: precisa reler a troca e os dois `turnosMes` no momento da
     * aprovação para revalidar contra concorrência antes de gravar. Aplica a
     * troca diretamente nos dois documentos — sem revisão/rollback dedicados
     * a Trocas neste MVP (histórico oficial fica em `trocasEscala.historico`
     * e nas notificações), mesma decisão do Escala-ICI/main.
     */
    suspend fun gestorAprovarEPublicar(
        trocaId: String,
        gestor: Colaborador,
        catalogo: Map<String, TipoTurnoEscalaIci>
    ): Result<Unit> = runCatching {
        withContext(Dispatchers.IO) {
            val agora = nowIso()
            firestore.runTransaction { tx ->
                val trocaRef = firestore.collection(CollectionTrocas).document(trocaId)
                val trocaSnapshot = tx.get(trocaRef)
                val troca = trocaSnapshot.toSolicitacaoTrocaOrNull() ?: error("Solicitação de troca não encontrada.")
                if (troca.status != StatusTroca.PENDENTE_GESTOR) {
                    error("Só é possível aprovar uma troca com status PENDENTE_GESTOR (atual: ${troca.status}).")
                }

                val solicitanteRef = firestore.collection(CollectionTurnosMes).document(troca.snapshotValidacao.solicitanteDocId)
                val destinatarioRef = firestore.collection(CollectionTurnosMes).document(troca.snapshotValidacao.destinatarioDocId)
                val usuarioSolicitanteRef = firestore.collection(CollectionUsuarios).document(troca.solicitanteLogin)
                val usuarioDestinatarioRef = firestore.collection(CollectionUsuarios).document(troca.destinatarioLogin)

                val solicitanteSnapshot = tx.get(solicitanteRef)
                val destinatarioSnapshot = tx.get(destinatarioRef)
                val usuarioSolicitanteSnapshot = tx.get(usuarioSolicitanteRef)
                val usuarioDestinatarioSnapshot = tx.get(usuarioDestinatarioRef)

                if (!solicitanteSnapshot.exists() || !destinatarioSnapshot.exists()) {
                    error("Escala publicada não encontrada para um dos colaboradores.")
                }
                if (solicitanteSnapshot.getString("equipeId") != troca.equipeId || destinatarioSnapshot.getString("equipeId") != troca.equipeId) {
                    error("Um dos colaboradores não pertence mais à equipe da troca.")
                }
                if (solicitanteSnapshot.getString("competencia") != troca.competencia || destinatarioSnapshot.getString("competencia") != troca.competencia) {
                    error("Um dos colaboradores não está mais na competência da troca.")
                }
                if (usuarioSolicitanteSnapshot.getBoolean("ativo") == false || usuarioDestinatarioSnapshot.getBoolean("ativo") == false) {
                    error("Um dos colaboradores está inativo — a troca não pode ser aplicada.")
                }

                val diasSolicitante = solicitanteSnapshot.toDiasMap()
                val diasDestinatario = destinatarioSnapshot.toDiasMap()
                if (trocaDesatualizada(troca.snapshotValidacao, diasSolicitante[troca.data], diasDestinatario[troca.data])) {
                    error("A escala mudou desde que a troca foi solicitada. Peça para recriar a solicitação.")
                }

                // Defesa em profundidade nº 3 (revisão 7K-3E-R2.1, seção 20):
                // além da checagem de desatualização acima (turno mudou?),
                // recalcula categoria/data/6x1/11h com os `turnosMes` lidos
                // agora mesmo, dentro da transação — mesma função de
                // elegibilidade do Passo 2/criação/aceite.
                val turnoMesSolicitante = solicitanteSnapshot.toTurnoMesEscalaIciOrNull()
                    ?: error("Escala publicada não encontrada para o solicitante.")
                val turnoMesDestinatario = destinatarioSnapshot.toTurnoMesEscalaIciOrNull()
                    ?: error("Escala publicada não encontrada para o destinatário.")
                val elegibilidade = avaliarElegibilidadeTroca(
                    referencia = referenciaAgora(),
                    data = troca.data,
                    turnosMesSolicitante = turnoMesSolicitante,
                    turnosMesDestinatario = turnoMesDestinatario,
                    catalogo = catalogo
                )
                if (elegibilidade is ElegibilidadeTroca.Inelegivel) {
                    error(mensagemInelegibilidade(elegibilidade.motivos, "A troca não pode mais ser aprovada porque as escalas foram alteradas e o resultado deixaria de atender às regras de jornada (6x1/descanso mínimo). Motivos: ${elegibilidade.motivos.joinToString()}"))
                }

                val (novosDiasSolicitante, novosDiasDestinatario) = aplicarTrocaNosDias(diasSolicitante, diasDestinatario, troca.data)
                // Mesmo passo 4 de gestorAprovarEPublicarTroca (trocasRepository.ts,
                // Escala-ICI/main): recalcular totais a partir dos novos `dias`, na
                // MESMA transação que grava a troca de dias — nunca uma escrita
                // separada depois do commit (evitaria estado parcialmente atualizado
                // se o app fechasse entre as duas escritas).
                val totaisSolicitante = calcularTotais(novosDiasSolicitante, catalogo)
                val totaisDestinatario = calcularTotais(novosDiasDestinatario, catalogo)

                tx.update(
                    solicitanteRef,
                    mapOf(
                        "dias" to novosDiasSolicitante.mapValues { (_, dia) -> dia.toWireMap() },
                        "totais" to totaisSolicitante.toWireMap(),
                        "atualizadoEm" to agora
                    )
                )
                tx.update(
                    destinatarioRef,
                    mapOf(
                        "dias" to novosDiasDestinatario.mapValues { (_, dia) -> dia.toWireMap() },
                        "totais" to totaisDestinatario.toWireMap(),
                        "atualizadoEm" to agora
                    )
                )
                val novoHistorico = troca.historico + EventoHistoricoTroca(
                    tipo = "APROVADA_PUBLICADA",
                    porLogin = gestor.login,
                    porNome = gestor.nome,
                    porPerfil = AtorTroca.GESTOR,
                    em = agora,
                    descricao = "Aprovada e publicada pelo gestor"
                )
                tx.update(
                    trocaRef,
                    mapOf(
                        "status" to StatusTroca.APROVADA_PUBLICADA.wireValue,
                        "atualizadoEm" to agora,
                        "aprovadoEm" to agora,
                        "publicadoEm" to agora,
                        "gestorLogin" to gestor.login,
                        "gestorNome" to gestor.nome,
                        "historico" to novoHistorico.map { it.toWireMap() }
                    )
                )
                listOf(troca.solicitanteLogin, troca.destinatarioLogin).forEach { destinatarioLogin ->
                    criarNotificacao(
                        destinatarioLogin = destinatarioLogin,
                        equipeId = troca.equipeId,
                        tipo = TipoNotificacaoTroca.TROCA_APROVADA_PUBLICADA,
                        titulo = "Troca aprovada e publicada",
                        mensagem = "A troca do dia ${troca.data} foi aprovada pelo gestor e já está na escala publicada.",
                        trocaId = trocaId,
                        criadoPorLogin = gestor.login,
                        em = agora
                    )?.let { tx.set(firestore.collection(CollectionNotificacoes).document(it.id), it.toWireMap()) }
                }
                null
            }.awaitTask()
        }
    }.onFailure { falha ->
        Log.w(LogTag, "[TrocasEscalaRepository] gestorAprovarEPublicar falhou trocaId=$trocaId", falha)
    }

    // --- Helpers internos ---

    private fun horarioDoDia(dia: DiaEscalaIci?, catalogo: Map<String, TipoTurnoEscalaIci>): Pair<String, String> {
        if (dia == null) return "" to ""
        val tipo = catalogo[dia.codigo]
        val inicio = dia.horaInicio ?: tipo?.horaInicio
        val fim = dia.horaFim ?: tipo?.horaFim
        val horario = if (inicio != null && fim != null) "$inicio–$fim" else ""
        return dia.codigo to horario
    }

    /** Não notifica quando o destinatário é quem executou a ação — mesma regra das Firestore Rules (`destinatarioLogin != criadoPorLogin`). */
    private fun criarNotificacao(
        destinatarioLogin: String,
        equipeId: String,
        tipo: TipoNotificacaoTroca,
        titulo: String,
        mensagem: String,
        trocaId: String,
        criadoPorLogin: String,
        em: String
    ): NotificacaoTroca? {
        if (destinatarioLogin == criadoPorLogin) return null
        return NotificacaoTroca(
            id = UUID.randomUUID().toString(),
            destinatarioLogin = destinatarioLogin,
            equipeId = equipeId,
            tipo = tipo,
            titulo = titulo,
            mensagem = mensagem,
            trocaId = trocaId,
            criadoPorLogin = criadoPorLogin,
            criadoEm = em,
            lidaEm = null
        )
    }

    private fun logOperacao(operacao: String, falha: Throwable, trocaId: String, equipeId: String) {
        Log.w(LogTag, "[TrocasEscalaRepository] $operacao falhou trocaId=$trocaId equipeId=$equipeId", falha)
    }

    private companion object {
        const val CollectionTrocas = "trocasEscala"
        const val CollectionNotificacoes = "notificacoesTroca"
        const val CollectionTurnosMes = "turnosMes"
        const val CollectionUsuarios = "usuarios"
        const val LogTag = "TrocasEscala"
    }
}

fun idDocumentoTurnosMes(equipeId: String, login: String, competencia: String): String = "${equipeId}_${login}_$competencia"

fun nowIso(): String = java.time.Instant.now().toString()

// --- Mapeamento Firestore <-> domínio ---

private fun DocumentSnapshot.toDiasMap(): Map<String, DiaEscalaIci> {
    @Suppress("UNCHECKED_CAST")
    val raw = get("dias") as? Map<String, Map<String, Any?>> ?: emptyMap()
    return raw.mapValues { (_, dia) -> dia.toDiaEscalaIci() }
}

/** Reconstrói o `TurnoMesEscalaIci` completo a partir de um snapshot de `turnosMes` — usado nas 3 defesas em profundidade para reavaliar [avaliarElegibilidadeTroca] com dados frescos do servidor (revisão 7K-3E-R2.1, seção 18-20). */
private fun DocumentSnapshot.toTurnoMesEscalaIciOrNull(): TurnoMesEscalaIci? {
    if (!exists()) return null
    return TurnoMesEscalaIci(
        login = getString("login") ?: return null,
        equipeId = getString("equipeId") ?: return null,
        competencia = getString("competencia") ?: return null,
        periodoInicio = getString("periodoInicio").orEmpty(),
        periodoFim = getString("periodoFim").orEmpty(),
        status = getString("status").orEmpty(),
        dias = toDiasMap()
    )
}

private fun Map<String, Any?>.toDiaEscalaIci(): DiaEscalaIci = DiaEscalaIci(
    codigo = this["c"] as? String ?: "",
    horaInicio = this["i"] as? String,
    horaFim = this["f"] as? String,
    minutos = (this["m"] as? Number)?.toInt(),
    viraDia = this["vd"] as? Boolean
)

private fun DiaEscalaIci.toWireMap(): Map<String, Any?> = buildMap {
    put("c", codigo)
    horaInicio?.let { put("i", it) }
    horaFim?.let { put("f", it) }
    minutos?.let { put("m", it) }
    viraDia?.let { put("vd", it) }
}

private fun DocumentSnapshot.toSolicitacaoTrocaOrNull(): SolicitacaoTroca? {
    if (!exists()) return null
    val trocaId = getString("trocaId") ?: id
    val equipeId = getString("equipeId") ?: return null
    val competencia = getString("competencia") ?: return null
    val status = StatusTroca.fromWire(getString("status")) ?: return null
    val snapshotRaw = get("snapshotValidacao") as? Map<*, *> ?: return null
    val snapshotValidacao = SnapshotValidacaoTroca(
        solicitanteDocId = snapshotRaw["solicitanteDocId"] as? String ?: return null,
        destinatarioDocId = snapshotRaw["destinatarioDocId"] as? String ?: return null,
        turnoSolicitanteOriginal = snapshotRaw["turnoSolicitanteOriginal"] as? String ?: "",
        turnoDestinatarioOriginal = snapshotRaw["turnoDestinatarioOriginal"] as? String ?: ""
    )
    @Suppress("UNCHECKED_CAST")
    val historicoRaw = get("historico") as? List<Map<String, Any?>> ?: emptyList()
    val historico = historicoRaw.map { it.toEventoHistoricoTroca() }

    return SolicitacaoTroca(
        trocaId = trocaId,
        equipeId = equipeId,
        competencia = competencia,
        solicitanteLogin = getString("solicitanteLogin") ?: return null,
        solicitanteNome = getString("solicitanteNome").orEmpty(),
        destinatarioLogin = getString("destinatarioLogin") ?: return null,
        destinatarioNome = getString("destinatarioNome").orEmpty(),
        data = getString("data") ?: return null,
        turnoSolicitanteAntes = getString("turnoSolicitanteAntes").orEmpty(),
        horarioSolicitanteAntes = getString("horarioSolicitanteAntes").orEmpty(),
        turnoDestinatarioAntes = getString("turnoDestinatarioAntes").orEmpty(),
        horarioDestinatarioAntes = getString("horarioDestinatarioAntes").orEmpty(),
        status = status,
        mensagemSolicitante = getString("mensagemSolicitante"),
        motivoRecusa = getString("motivoRecusa"),
        criadoEm = getString("criadoEm").orEmpty(),
        atualizadoEm = getString("atualizadoEm").orEmpty(),
        respondidoEm = getString("respondidoEm"),
        aprovadoEm = getString("aprovadoEm"),
        publicadoEm = getString("publicadoEm"),
        gestorLogin = getString("gestorLogin"),
        gestorNome = getString("gestorNome"),
        historico = historico,
        snapshotValidacao = snapshotValidacao
    )
}

private fun Map<String, Any?>.toEventoHistoricoTroca(): EventoHistoricoTroca = EventoHistoricoTroca(
    tipo = this["tipo"] as? String ?: "",
    porLogin = this["porLogin"] as? String,
    porNome = this["porNome"] as? String,
    porPerfil = AtorTroca.fromWire(this["porPerfil"] as? String),
    em = this["em"] as? String ?: "",
    descricao = this["descricao"] as? String ?: ""
)

private fun EventoHistoricoTroca.toWireMap(): Map<String, Any?> = mapOf(
    "tipo" to tipo,
    "porLogin" to porLogin,
    "porNome" to porNome,
    "porPerfil" to porPerfil.wireValue,
    "em" to em,
    "descricao" to descricao
)

private fun SolicitacaoTroca.toWireMap(): Map<String, Any?> = mapOf(
    "trocaId" to trocaId,
    "equipeId" to equipeId,
    "competencia" to competencia,
    "solicitanteLogin" to solicitanteLogin,
    "solicitanteNome" to solicitanteNome,
    "destinatarioLogin" to destinatarioLogin,
    "destinatarioNome" to destinatarioNome,
    "data" to data,
    "turnoSolicitanteAntes" to turnoSolicitanteAntes,
    "horarioSolicitanteAntes" to horarioSolicitanteAntes,
    "turnoDestinatarioAntes" to turnoDestinatarioAntes,
    "horarioDestinatarioAntes" to horarioDestinatarioAntes,
    "status" to status.wireValue,
    "mensagemSolicitante" to mensagemSolicitante,
    "motivoRecusa" to motivoRecusa,
    "criadoEm" to criadoEm,
    "atualizadoEm" to atualizadoEm,
    "respondidoEm" to respondidoEm,
    "aprovadoEm" to aprovadoEm,
    "publicadoEm" to publicadoEm,
    "gestorLogin" to gestorLogin,
    "gestorNome" to gestorNome,
    "historico" to historico.map { it.toWireMap() },
    "snapshotValidacao" to mapOf(
        "solicitanteDocId" to snapshotValidacao.solicitanteDocId,
        "destinatarioDocId" to snapshotValidacao.destinatarioDocId,
        "turnoSolicitanteOriginal" to snapshotValidacao.turnoSolicitanteOriginal,
        "turnoDestinatarioOriginal" to snapshotValidacao.turnoDestinatarioOriginal
    )
)

private fun DocumentSnapshot.toNotificacaoTrocaOrNull(): NotificacaoTroca? {
    if (!exists()) return null
    val tipo = TipoNotificacaoTroca.fromWire(getString("tipo")) ?: return null
    return NotificacaoTroca(
        id = getString("id") ?: id,
        destinatarioLogin = getString("destinatarioLogin") ?: return null,
        equipeId = getString("equipeId") ?: return null,
        tipo = tipo,
        titulo = getString("titulo").orEmpty(),
        mensagem = getString("mensagem").orEmpty(),
        trocaId = getString("trocaId") ?: return null,
        criadoPorLogin = getString("criadoPorLogin").orEmpty(),
        criadoEm = getString("criadoEm").orEmpty(),
        lidaEm = getString("lidaEm"),
        acao = getString("acao") ?: "ABRIR_TROCA"
    )
}

private fun NotificacaoTroca.toWireMap(): Map<String, Any?> = mapOf(
    "id" to id,
    "destinatarioLogin" to destinatarioLogin,
    "equipeId" to equipeId,
    "tipo" to tipo.wireValue,
    "titulo" to titulo,
    "mensagem" to mensagem,
    "trocaId" to trocaId,
    "criadoPorLogin" to criadoPorLogin,
    "criadoEm" to criadoEm,
    "lidaEm" to lidaEm,
    "acao" to acao
)
