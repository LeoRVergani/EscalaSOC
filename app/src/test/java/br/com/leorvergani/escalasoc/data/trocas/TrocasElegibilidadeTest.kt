package br.com.leorvergani.escalasoc.data.trocas

import br.com.leorvergani.escalasoc.data.escalaici.ColegaTurnoDia
import br.com.leorvergani.escalasoc.data.escalaici.DiaEscalaIci
import br.com.leorvergani.escalasoc.data.escalaici.TipoTurnoEscalaIci
import br.com.leorvergani.escalasoc.data.escalaici.TurnoMesEscalaIci
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Cobre [resolverDiasElegiveis]/[resolverColegasElegiveis] — passos 1 e 2 do
 * assistente de Trocas (revisão 7K-3E-R2.1, seções 13/15/33/34). Datas de
 * "hoje" são sempre injetadas via [ReferenciaTemporal] — nenhum teste chama
 * `LocalDate.now()`.
 */
class TrocasElegibilidadeTest {
    private val catalogo = mapOf(
        "M" to TipoTurnoEscalaIci("M", "Manhã", "TRABALHO", "07:00", "13:00", 360, false, false),
        "T" to TipoTurnoEscalaIci("T", "Tarde", "TRABALHO", "13:00", "19:00", 360, false, false),
        "N" to TipoTurnoEscalaIci("N", "Noite", "TRABALHO", "19:00", "01:00", 360, true, false),
        "DF" to TipoTurnoEscalaIci("DF", "Descanso", "DESCANSO", null, null, 0, false, false)
    )

    private fun dia(codigo: String) = DiaEscalaIci(codigo, null, null, null, null)

    private fun turnoMes(login: String, dias: Map<String, String>, periodoInicio: String = "2026-08-01", periodoFim: String = "2026-08-31") =
        TurnoMesEscalaIci(
            login = login,
            equipeId = "soc",
            competencia = "2026-08",
            periodoInicio = periodoInicio,
            periodoFim = periodoFim,
            status = "PUBLICADA",
            dias = dias.mapValues { (_, codigo) -> dia(codigo) }
        )

    private fun colega(login: String, codigo: String) = ColegaTurnoDia(login = login, nome = login, codigo = codigo)

    // --- Passo 1: resolverDiasElegiveis ---

    // Hoje = 2026-08-09: 2026-08-08 (passado) e 2026-07-26 (passado, mês anterior) excluídos; 2026-08-10 (futuro) elegível.
    @Test
    fun `datas passadas sao excluidas e datas futuras elegiveis`() {
        val referencia = ReferenciaTemporal("2026-08-09", "10:00")
        val escala = turnoMes(
            "lvergani",
            mapOf("2026-07-26" to "M", "2026-08-08" to "M", "2026-08-10" to "M"),
            periodoInicio = "2026-07-26", periodoFim = "2026-08-25"
        )
        val resultado = resolverDiasElegiveis(referencia, escala, catalogo)
        assertEquals(listOf("2026-08-10"), resultado.elegiveis)
        assertEquals(2, resultado.excluidos[MotivoInelegibilidadeTroca.DATA_PASSADA])
    }

    @Test
    fun `hoje com turno ja iniciado e excluido`() {
        val referencia = ReferenciaTemporal("2026-08-09", "08:00")
        val escala = turnoMes("lvergani", mapOf("2026-08-09" to "M"))
        val resultado = resolverDiasElegiveis(referencia, escala, catalogo)
        assertTrue(resultado.elegiveis.isEmpty())
        assertEquals(1, resultado.excluidos[MotivoInelegibilidadeTroca.TURNO_JA_INICIADO])
    }

    @Test
    fun `hoje com turno ainda nao iniciado e elegivel`() {
        val referencia = ReferenciaTemporal("2026-08-09", "05:00")
        val escala = turnoMes("lvergani", mapOf("2026-08-09" to "M"))
        val resultado = resolverDiasElegiveis(referencia, escala, catalogo)
        assertEquals(listOf("2026-08-09"), resultado.elegiveis)
    }

    @Test
    fun `dia de categoria nao trabalho e excluido`() {
        val referencia = ReferenciaTemporal("2026-08-01", "00:00")
        val escala = turnoMes("lvergani", mapOf("2026-08-10" to "M", "2026-08-11" to "DF"))
        val resultado = resolverDiasElegiveis(referencia, escala, catalogo)
        assertEquals(listOf("2026-08-10"), resultado.elegiveis)
        assertEquals(1, resultado.excluidos[MotivoInelegibilidadeTroca.SOLICITANTE_NAO_TRABALHA])
    }

    // Passo 1 já antecipa "solicitação ativa" — não deve nem listar o dia (seção 34).
    @Test
    fun `dia com solicitacao ativa e excluido do Passo 1`() {
        val referencia = ReferenciaTemporal("2026-08-01", "00:00")
        val escala = turnoMes("lvergani", mapOf("2026-08-10" to "M"))
        val resultado = resolverDiasElegiveis(referencia, escala, catalogo, datasComSolicitacaoAtiva = setOf("2026-08-10"))
        assertTrue(resultado.elegiveis.isEmpty())
        assertEquals(1, resultado.excluidos[MotivoInelegibilidadeTroca.SOLICITACAO_ATIVA])
    }

    // --- Passo 2: resolverColegasElegiveis ---

    @Test
    fun `colega com turno diferente e elegivel de fato simulando 6x1 e 11h`() {
        val referencia = ReferenciaTemporal("2026-08-01", "00:00")
        val solicitante = turnoMes("lvergani", mapOf("2026-08-10" to "M"))
        val destinatario = turnoMes("ataborda", mapOf("2026-08-10" to "T"))
        val candidatos = listOf(colega("lvergani", "M"), colega("ataborda", "T"))
        val resultado = resolverColegasElegiveis(
            referencia = referencia,
            data = "2026-08-10",
            candidatosDoDia = candidatos,
            loginAtual = "lvergani",
            ativos = setOf("lvergani", "ataborda"),
            turnosMesSolicitante = solicitante,
            turnosMesPorLogin = mapOf("lvergani" to solicitante, "ataborda" to destinatario),
            catalogo = catalogo,
            existeSolicitacaoAtiva = false
        )
        assertEquals(listOf("ataborda"), resultado.finais.map { it.login })
    }

    @Test
    fun `colega com mesmo turno e excluido por MESMO_TURNO`() {
        val referencia = ReferenciaTemporal("2026-08-01", "00:00")
        val solicitante = turnoMes("lvergani", mapOf("2026-08-10" to "M"))
        val destinatario = turnoMes("ataborda", mapOf("2026-08-10" to "M"))
        val candidatos = listOf(colega("lvergani", "M"), colega("ataborda", "M"))
        val resultado = resolverColegasElegiveis(
            referencia, "2026-08-10", candidatos, "lvergani", setOf("lvergani", "ataborda"),
            solicitante, mapOf("lvergani" to solicitante, "ataborda" to destinatario), catalogo, false
        )
        assertTrue(resultado.finais.isEmpty())
        assertEquals(1, resultado.excluidosPorJornada[MotivoInelegibilidadeTroca.MESMO_TURNO])
    }

    @Test
    fun `colega em ferias-X e excluido por DESTINATARIO_NAO_TRABALHA (reproducao do bug real de X ferias)`() {
        val referencia = ReferenciaTemporal("2026-08-01", "00:00")
        val catalogoComFerias = catalogo + ("X" to TipoTurnoEscalaIci("X", "Férias", "AUSENCIA", null, null, 0, false, false))
        val solicitante = turnoMes("lvergani", mapOf("2026-08-10" to "M"))
        val destinatario = turnoMes("alamancio", mapOf("2026-08-10" to "X"))
        val candidatos = listOf(colega("lvergani", "M"), colega("alamancio", "X"))
        val resultado = resolverColegasElegiveis(
            referencia, "2026-08-10", candidatos, "lvergani", setOf("lvergani", "alamancio"),
            solicitante, mapOf("lvergani" to solicitante, "alamancio" to destinatario), catalogoComFerias, false
        )
        assertTrue(resultado.finais.isEmpty())
        assertEquals(1, resultado.excluidosPorJornada[MotivoInelegibilidadeTroca.DESTINATARIO_NAO_TRABALHA])
    }

    @Test
    fun `usuario inativo e excluido antes mesmo de simular a troca`() {
        val referencia = ReferenciaTemporal("2026-08-01", "00:00")
        val solicitante = turnoMes("lvergani", mapOf("2026-08-10" to "M"))
        val destinatario = turnoMes("ataborda", mapOf("2026-08-10" to "T"))
        val candidatos = listOf(colega("lvergani", "M"), colega("ataborda", "T"))
        val resultado = resolverColegasElegiveis(
            referencia, "2026-08-10", candidatos, "lvergani", setOf("lvergani"),
            solicitante, mapOf("lvergani" to solicitante, "ataborda" to destinatario), catalogo, false
        )
        assertTrue(resultado.finais.isEmpty())
        assertEquals(1, resultado.inativo)
    }

    @Test
    fun `o proprio usuario nunca aparece como candidato a si mesmo`() {
        val referencia = ReferenciaTemporal("2026-08-01", "00:00")
        val solicitante = turnoMes("lvergani", mapOf("2026-08-10" to "M"))
        val candidatos = listOf(colega("lvergani", "M"))
        val resultado = resolverColegasElegiveis(
            referencia, "2026-08-10", candidatos, "lvergani", setOf("lvergani"),
            solicitante, mapOf("lvergani" to solicitante), catalogo, false
        )
        assertTrue(resultado.finais.isEmpty())
        assertEquals(1, resultado.mesmoUsuario)
        assertFalse(resultado.finais.any { it.login == "lvergani" })
    }

    // Alerta 6x1 antigo, totalmente anterior e desconectado da data trocada, não deve esconder o candidato.
    @Test
    fun `alerta 6x1 antigo desconectado da data trocada nao esconde o colega`() {
        val referencia = ReferenciaTemporal("2026-08-01", "00:00")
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
        val candidatos = listOf(colega("lvergani", "T"), colega("ataborda", "N"))
        val resultado = resolverColegasElegiveis(
            referencia, "2026-08-20", candidatos, "lvergani", setOf("lvergani", "ataborda"),
            solicitante, mapOf("lvergani" to solicitante, "ataborda" to destinatario), catalogo, false
        )
        assertEquals(listOf("ataborda"), resultado.finais.map { it.login })
    }
}
