package br.com.leorvergani.escalasoc.data.trocas

import br.com.leorvergani.escalasoc.data.escalaici.DiaEscalaIci
import br.com.leorvergani.escalasoc.data.escalaici.TipoTurnoEscalaIci
import br.com.leorvergani.escalasoc.data.escalaici.TurnoMesEscalaIci
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Cobre [avaliarElegibilidadeTroca] — função central de elegibilidade da
 * revisão 7K-3E-R2.1 (seção 12), usada no Passo 2 do assistente e nas 3
 * defesas em profundidade (criação/aceite/aprovação). Nenhum teste aqui
 * chama `LocalDate.now()`: toda referência de "hoje" é injetada via
 * [ReferenciaTemporal].
 */
class ElegibilidadeTrocaTest {
    private val catalogo = mapOf(
        "M" to TipoTurnoEscalaIci("M", "Manhã", "TRABALHO", "07:00", "13:00", 360, false, false),
        "T" to TipoTurnoEscalaIci("T", "Tarde", "TRABALHO", "13:00", "19:00", 360, false, false),
        "N" to TipoTurnoEscalaIci("N", "Noite", "TRABALHO", "19:00", "01:00", 360, true, false),
        "DF" to TipoTurnoEscalaIci("DF", "Descanso", "DESCANSO", null, null, 0, false, false),
        "DU" to TipoTurnoEscalaIci("DU", "Descanso", "DESCANSO", null, null, 0, false, false),
        "X" to TipoTurnoEscalaIci("X", "Férias", "AUSENCIA", null, null, 0, false, false),
        "BH" to TipoTurnoEscalaIci("BH", "Banco de horas", "COMPENSACAO", null, null, 0, false, false)
    )

    private fun dia(codigo: String) = DiaEscalaIci(codigo, null, null, null, null)

    private fun turnoMes(
        login: String,
        dias: Map<String, String>,
        periodoInicio: String = "2026-08-01",
        periodoFim: String = "2026-08-31"
    ) = TurnoMesEscalaIci(
        login = login,
        equipeId = "soc",
        competencia = "2026-08",
        periodoInicio = periodoInicio,
        periodoFim = periodoFim,
        status = "PUBLICADA",
        dias = dias.mapValues { (_, codigo) -> dia(codigo) }
    )

    private val referencia = ReferenciaTemporal("2026-08-01", "00:00")

    @Test
    fun `data passada e inelegivel`() {
        val solicitante = turnoMes("lvergani", mapOf("2026-07-31" to "M"))
        val destinatario = turnoMes("ataborda", mapOf("2026-07-31" to "T"))
        val resultado = avaliarElegibilidadeTroca(referencia, "2026-07-31", solicitante, destinatario, catalogo)
        assertTrue(resultado is ElegibilidadeTroca.Inelegivel)
        assertTrue((resultado as ElegibilidadeTroca.Inelegivel).motivos.contains(MotivoInelegibilidadeTroca.DATA_PASSADA)
        )
    }

    @Test
    fun `turno de hoje ja iniciado e inelegivel`() {
        val hoje = ReferenciaTemporal("2026-08-10", "08:00")
        val solicitante = turnoMes("lvergani", mapOf("2026-08-10" to "M"))
        val destinatario = turnoMes("ataborda", mapOf("2026-08-10" to "T"))
        val resultado = avaliarElegibilidadeTroca(hoje, "2026-08-10", solicitante, destinatario, catalogo)
        assertTrue((resultado as ElegibilidadeTroca.Inelegivel).motivos.contains(MotivoInelegibilidadeTroca.TURNO_JA_INICIADO))
    }

    @Test
    fun `turno de hoje ainda nao iniciado e elegivel quanto a esse motivo`() {
        val hoje = ReferenciaTemporal("2026-08-10", "06:00")
        val solicitante = turnoMes("lvergani", mapOf("2026-08-10" to "M"))
        val destinatario = turnoMes("ataborda", mapOf("2026-08-10" to "T"))
        val resultado = avaliarElegibilidadeTroca(hoje, "2026-08-10", solicitante, destinatario, catalogo)
        assertEquals(ElegibilidadeTroca.Elegivel, resultado)
    }

    // Categoria decide elegibilidade: M/T/N (TRABALHO) elegíveis; X/DF/DU/BH (não-TRABALHO) excluídos.
    @Test
    fun `categoria TRABALHO e elegivel M-T-N`() {
        listOf("M" to "T", "T" to "N", "N" to "M").forEach { (codigoSolicitante, codigoDestinatario) ->
            val solicitante = turnoMes("lvergani", mapOf("2026-08-10" to codigoSolicitante))
            val destinatario = turnoMes("ataborda", mapOf("2026-08-10" to codigoDestinatario))
            val resultado = avaliarElegibilidadeTroca(referencia, "2026-08-10", solicitante, destinatario, catalogo)
            assertEquals("$codigoSolicitante x $codigoDestinatario deveria ser elegível", ElegibilidadeTroca.Elegivel, resultado)
        }
    }

    @Test
    fun `categoria nao TRABALHO e inelegivel X-DF-DU-BH`() {
        listOf("X", "DF", "DU", "BH").forEach { codigoAusencia ->
            val solicitante = turnoMes("lvergani", mapOf("2026-08-10" to codigoAusencia))
            val destinatario = turnoMes("ataborda", mapOf("2026-08-10" to "M"))
            val resultado = avaliarElegibilidadeTroca(referencia, "2026-08-10", solicitante, destinatario, catalogo)
            assertTrue(
                "$codigoAusencia deveria ser inelegível",
                (resultado as ElegibilidadeTroca.Inelegivel).motivos.contains(MotivoInelegibilidadeTroca.SOLICITANTE_NAO_TRABALHA)
            )
        }
    }

    @Test
    fun `mesmo turno nos dois lados e inelegivel`() {
        val solicitante = turnoMes("lvergani", mapOf("2026-08-10" to "M"))
        val destinatario = turnoMes("ataborda", mapOf("2026-08-10" to "M"))
        val resultado = avaliarElegibilidadeTroca(referencia, "2026-08-10", solicitante, destinatario, catalogo)
        assertTrue((resultado as ElegibilidadeTroca.Inelegivel).motivos.contains(MotivoInelegibilidadeTroca.MESMO_TURNO))
    }

    @Test
    fun `solicitacao ativa pre-calculada pelo chamador torna inelegivel`() {
        val solicitante = turnoMes("lvergani", mapOf("2026-08-10" to "M"))
        val destinatario = turnoMes("ataborda", mapOf("2026-08-10" to "T"))
        val resultado = avaliarElegibilidadeTroca(referencia, "2026-08-10", solicitante, destinatario, catalogo, existeSolicitacaoAtiva = true)
        assertTrue((resultado as ElegibilidadeTroca.Inelegivel).motivos.contains(MotivoInelegibilidadeTroca.SOLICITACAO_ATIVA))
    }

    // --- 6x1 (seção 21): 4 casos ---

    // Uma troca só existe entre dois códigos já TRABALHO no mesmo dia (categoria filtrada nos dois
    // lados) — por isso o próprio dia trocado nunca muda se "conta" ou não para o 6x1 (ele já contava
    // antes, com o código do outro colega, e continua contando depois, só que com o código trocado).
    // O que o 6x1 detecta aqui é uma sequência que JÁ inclui/alcança a data trocada — pré-existente
    // à simulação — não uma sequência criada pela troca em si (seção 21).

    // Caso 1: 6 dias consecutivos terminando na data trocada — permitido (limite é 6, só 7 bloqueia).
    @Test
    fun `6x1 caso 1 - seis dias consecutivos ate a data trocada e elegivel`() {
        val solicitante = turnoMes(
            "lvergani",
            mapOf("2026-08-01" to "T", "2026-08-02" to "T", "2026-08-03" to "T", "2026-08-04" to "T", "2026-08-05" to "T", "2026-08-06" to "T", "2026-08-07" to "DF"),
            periodoInicio = "2026-08-01", periodoFim = "2026-08-08"
        )
        val destinatario = turnoMes(
            "ataborda",
            mapOf("2026-08-05" to "DF", "2026-08-06" to "N", "2026-08-07" to "DF"),
            periodoInicio = "2026-08-01", periodoFim = "2026-08-08"
        )
        val resultado = avaliarElegibilidadeTroca(referencia, "2026-08-06", solicitante, destinatario, catalogo)
        assertEquals(ElegibilidadeTroca.Elegivel, resultado)
    }

    // Caso 2: sétimo dia consecutivo do SOLICITANTE alcançando a data trocada — bloqueado.
    @Test
    fun `6x1 caso 2 - setimo dia consecutivo do solicitante e bloqueado`() {
        val solicitante = turnoMes(
            "lvergani",
            mapOf("2026-08-01" to "M", "2026-08-02" to "M", "2026-08-03" to "M", "2026-08-04" to "M", "2026-08-05" to "M", "2026-08-06" to "M", "2026-08-07" to "M"),
            periodoInicio = "2026-08-01", periodoFim = "2026-08-08"
        )
        val destinatario = turnoMes(
            "ataborda",
            mapOf("2026-08-06" to "DF", "2026-08-07" to "T", "2026-08-08" to "DF"),
            periodoInicio = "2026-08-01", periodoFim = "2026-08-08"
        )
        val resultado = avaliarElegibilidadeTroca(referencia, "2026-08-07", solicitante, destinatario, catalogo)
        assertTrue((resultado as ElegibilidadeTroca.Inelegivel).motivos.contains(MotivoInelegibilidadeTroca.SEQUENCIA_7_DIAS_SOLICITANTE))
        assertTrue(!resultado.motivos.contains(MotivoInelegibilidadeTroca.SEQUENCIA_7_DIAS_DESTINATARIO))
    }

    // Caso 3: sétimo dia consecutivo do DESTINATÁRIO alcançando a data trocada — bloqueado (espelho do caso 2).
    @Test
    fun `6x1 caso 3 - setimo dia consecutivo do destinatario e bloqueado`() {
        val solicitante = turnoMes(
            "lvergani",
            mapOf("2026-08-06" to "DF", "2026-08-07" to "M", "2026-08-08" to "DF"),
            periodoInicio = "2026-08-01", periodoFim = "2026-08-08"
        )
        val destinatario = turnoMes(
            "ataborda",
            mapOf("2026-08-01" to "T", "2026-08-02" to "T", "2026-08-03" to "T", "2026-08-04" to "T", "2026-08-05" to "T", "2026-08-06" to "T", "2026-08-07" to "T"),
            periodoInicio = "2026-08-01", periodoFim = "2026-08-08"
        )
        val resultado = avaliarElegibilidadeTroca(referencia, "2026-08-07", solicitante, destinatario, catalogo)
        assertTrue((resultado as ElegibilidadeTroca.Inelegivel).motivos.contains(MotivoInelegibilidadeTroca.SEQUENCIA_7_DIAS_DESTINATARIO))
        assertTrue(!resultado.motivos.contains(MotivoInelegibilidadeTroca.SEQUENCIA_7_DIAS_SOLICITANTE))
    }

    // Caso 4: o pico da sequência (7º dia) acontece alguns dias DEPOIS da data trocada, não nela —
    // confirma que o filtro usa "dataSequencia >= data", não só "== data".
    @Test
    fun `6x1 caso 4 - violacao detectada mesmo quando o pico da sequencia e dias depois da data trocada`() {
        val destinatario = turnoMes(
            "ataborda",
            mapOf(
                "2026-08-10" to "N",
                "2026-08-11" to "M", "2026-08-12" to "M", "2026-08-13" to "M",
                "2026-08-14" to "M", "2026-08-15" to "M", "2026-08-16" to "M"
            ),
            periodoInicio = "2026-08-01", periodoFim = "2026-08-20"
        )
        val solicitante = turnoMes(
            "lvergani",
            mapOf("2026-08-09" to "DF", "2026-08-10" to "T", "2026-08-11" to "DF"),
            periodoInicio = "2026-08-01", periodoFim = "2026-08-20"
        )
        val resultado = avaliarElegibilidadeTroca(referencia, "2026-08-10", solicitante, destinatario, catalogo)
        assertTrue((resultado as ElegibilidadeTroca.Inelegivel).motivos.contains(MotivoInelegibilidadeTroca.SEQUENCIA_7_DIAS_DESTINATARIO))
    }

    // Uma sequência crítica antiga, totalmente ANTES da data trocada e desconectada dela, não deve
    // reprovar o candidato (seção 8 da revisão: "não usar alerta antigo desconectado para esconder colegas").
    @Test
    fun `alerta 6x1 antigo e totalmente anterior a data trocada nao invalida a troca`() {
        val solicitante = turnoMes(
            "lvergani",
            mapOf(
                "2026-08-01" to "M", "2026-08-02" to "M", "2026-08-03" to "M", "2026-08-04" to "M",
                "2026-08-05" to "M", "2026-08-06" to "M", "2026-08-07" to "M",
                "2026-08-19" to "DF", "2026-08-20" to "T", "2026-08-21" to "DF"
            ),
            periodoInicio = "2026-08-01", periodoFim = "2026-08-25"
        )
        val destinatario = turnoMes(
            "ataborda",
            mapOf("2026-08-19" to "DF", "2026-08-20" to "N", "2026-08-21" to "DF"),
            periodoInicio = "2026-08-01", periodoFim = "2026-08-25"
        )
        val resultado = avaliarElegibilidadeTroca(referencia, "2026-08-20", solicitante, destinatario, catalogo)
        assertEquals(ElegibilidadeTroca.Elegivel, resultado)
    }

    // --- 11h (seção 21) ---

    // "D-1 termina 01:00 (turno N virando a noite) -> D começa 07:00 = 6h, inválido"
    @Test
    fun `descanso menor que 11h apos a troca bloqueia`() {
        val solicitante = turnoMes("lvergani", mapOf("2026-08-09" to "N", "2026-08-10" to "T", "2026-08-11" to "DF"))
        val destinatario = turnoMes("ataborda", mapOf("2026-08-09" to "DF", "2026-08-10" to "M", "2026-08-11" to "DF"))
        // Após a troca: lvergani fica com N em 09 (inalterado) e M em 10 (herdado de ataborda) -> só 6h de descanso.
        val resultado = avaliarElegibilidadeTroca(referencia, "2026-08-10", solicitante, destinatario, catalogo)
        assertTrue((resultado as ElegibilidadeTroca.Inelegivel).motivos.contains(MotivoInelegibilidadeTroca.DESCANSO_11H_SOLICITANTE))
    }

    // "D-1 termina 19:00 (turno T) -> D começa 07:00 no dia seguinte = 12h, válido"
    @Test
    fun `descanso de 12h ou mais apos a troca nao bloqueia`() {
        val solicitante = turnoMes("lvergani", mapOf("2026-08-09" to "T", "2026-08-10" to "T", "2026-08-11" to "DF"))
        val destinatario = turnoMes("ataborda", mapOf("2026-08-09" to "DF", "2026-08-10" to "M", "2026-08-11" to "DF"))
        // Após a troca: lvergani fica com T em 09 (inalterado) e M em 10 (herdado de ataborda) -> 12h de descanso.
        val resultado = avaliarElegibilidadeTroca(referencia, "2026-08-10", solicitante, destinatario, catalogo)
        assertEquals(ElegibilidadeTroca.Elegivel, resultado)
    }

    // --- Revalidação (seções 18-20): elegível na criação, deixa de ser elegível antes do aceite/aprovação ---

    @Test
    fun `troca elegivel no momento da criacao pode se tornar inelegivel se a escala mudar antes da revalidacao`() {
        val solicitanteOriginal = turnoMes("lvergani", mapOf("2026-08-10" to "M", "2026-08-11" to "DF"))
        val destinatarioOriginal = turnoMes("ataborda", mapOf("2026-08-10" to "T", "2026-08-11" to "DF"))
        assertEquals(ElegibilidadeTroca.Elegivel, avaliarElegibilidadeTroca(referencia, "2026-08-10", solicitanteOriginal, destinatarioOriginal, catalogo))

        // Escala do destinatário mudou (ex.: gestor editou) para folga -> ele deixou de trabalhar nesse dia.
        val destinatarioAlterado = turnoMes("ataborda", mapOf("2026-08-10" to "DF", "2026-08-11" to "DF"))
        val resultado = avaliarElegibilidadeTroca(referencia, "2026-08-10", solicitanteOriginal, destinatarioAlterado, catalogo)
        assertTrue((resultado as ElegibilidadeTroca.Inelegivel).motivos.contains(MotivoInelegibilidadeTroca.DESTINATARIO_NAO_TRABALHA))
    }

    @Test
    fun `mensagemInelegibilidade usa mensagem especifica para solicitacao ativa e cai no padrao para motivos de jornada`() {
        assertEquals(
            "Você já tem uma solicitação em andamento para esse dia.",
            mensagemInelegibilidade(setOf(MotivoInelegibilidadeTroca.SOLICITACAO_ATIVA), "padrão")
        )
        assertEquals(
            "padrão",
            mensagemInelegibilidade(setOf(MotivoInelegibilidadeTroca.SEQUENCIA_7_DIAS_SOLICITANTE), "padrão")
        )
    }
}
