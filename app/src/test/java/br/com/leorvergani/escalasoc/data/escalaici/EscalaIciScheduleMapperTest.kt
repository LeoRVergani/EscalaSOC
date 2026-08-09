package br.com.leorvergani.escalasoc.data.escalaici

import br.com.leorvergani.escalasoc.domain.model.ShiftType
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Test

class EscalaIciScheduleMapperTest {
    private val usuario = UsuarioEscalaIci(
        login = "lvergani",
        nome = "Leonardo Vergani",
        email = "lvergani@ici.tec.br",
        cargo = "Analista",
        equipeId = "soc",
        nivelHierarquico = 10,
        turnoPadrao = "M",
        ativo = true,
        perfil = "ANALISTA_SOC",
        escopo = "EQUIPE"
    )

    private val catalogo = mapOf(
        "M" to TipoTurnoEscalaIci("M", "Manhã", "TRABALHO", "07:00", "13:00", 360, false, false),
        "DF" to TipoTurnoEscalaIci("DF", "Descanso", "DESCANSO", null, null, 0, false, false)
    )

    private fun turno(dias: Map<String, DiaEscalaIci>) = TurnoMesEscalaIci(
        login = "lvergani",
        equipeId = "soc",
        competencia = "2026-08",
        periodoInicio = "2026-07-26",
        periodoFim = "2026-08-25",
        status = StatusPublicada,
        dias = dias
    )

    @Test
    fun `usa catalogo para horario e descricao quando dia nao tem override`() {
        val turnoMes = turno(mapOf("2026-08-10" to DiaEscalaIci("M", null, null, null, null)))
        val scale = EscalaIciScheduleMapper.map(turnoMes, usuario, catalogo)
        val dia = scale.days.single()
        assertEquals(LocalDate.of(2026, 8, 10), dia.date)
        assertEquals(ShiftType.MANHA, dia.type)
        assertEquals("Manhã", dia.label)
        assertEquals("07:00", dia.startTime)
        assertEquals("13:00", dia.endTime)
    }

    @Test
    fun `override do dia tem prioridade sobre o catalogo`() {
        val turnoMes = turno(mapOf("2026-08-10" to DiaEscalaIci("M", "08:00", "14:00", null, null)))
        val scale = EscalaIciScheduleMapper.map(turnoMes, usuario, catalogo)
        val dia = scale.days.single()
        assertEquals("08:00", dia.startTime)
        assertEquals("14:00", dia.endTime)
    }

    @Test
    fun `codigo desconhecido cai no mapeamento por categoria`() {
        val catalogoComCodigoNovo = catalogo + ("ZZ" to TipoTurnoEscalaIci("ZZ", "Turno especial", "EXTRA", "09:00", "17:00", 480, false, false))
        val turnoMes = turno(mapOf("2026-08-10" to DiaEscalaIci("ZZ", null, null, null, null)))
        val scale = EscalaIciScheduleMapper.map(turnoMes, usuario, catalogoComCodigoNovo)
        assertEquals(ShiftType.HORA_EXTRA, scale.days.single().type)
    }

    @Test
    fun `codigo folga mapeia para ShiftType FOLGA`() {
        val turnoMes = turno(mapOf("2026-08-11" to DiaEscalaIci("DF", null, null, null, null)))
        val scale = EscalaIciScheduleMapper.map(turnoMes, usuario, catalogo)
        assertEquals(ShiftType.FOLGA, scale.days.single().type)
    }

    @Test
    fun `dias ficam ordenados por data`() {
        val turnoMes = turno(
            mapOf(
                "2026-08-12" to DiaEscalaIci("M", null, null, null, null),
                "2026-08-10" to DiaEscalaIci("M", null, null, null, null),
                "2026-08-11" to DiaEscalaIci("DF", null, null, null, null)
            )
        )
        val scale = EscalaIciScheduleMapper.map(turnoMes, usuario, catalogo)
        assertEquals(
            listOf(LocalDate.of(2026, 8, 10), LocalDate.of(2026, 8, 11), LocalDate.of(2026, 8, 12)),
            scale.days.map { it.date }
        )
    }

    @Test
    fun `periodo vem de periodoInicio e periodoFim`() {
        val turnoMes = turno(emptyMap())
        val scale = EscalaIciScheduleMapper.map(turnoMes, usuario, catalogo)
        assertEquals(LocalDate.of(2026, 7, 26), scale.periodStart)
        assertEquals(LocalDate.of(2026, 8, 25), scale.periodEnd)
    }

    @Test
    fun `selectedCollaborator usa o nome do usuario`() {
        val turnoMes = turno(emptyMap())
        val scale = EscalaIciScheduleMapper.map(turnoMes, usuario, catalogo)
        assertEquals("Leonardo Vergani", scale.selectedCollaborator)
    }

    @Test
    fun `selectedCollaborator cai para o login quando nome esta em branco`() {
        val turnoMes = turno(emptyMap())
        val scale = EscalaIciScheduleMapper.map(turnoMes, usuario.copy(nome = ""), catalogo)
        assertEquals("lvergani", scale.selectedCollaborator)
    }

    /**
     * Revisão 7K-3E-R1, seção 9: prova que uma mudança recebida de
     * `turnosMes` (o que um listener em tempo real entregaria após uma troca
     * aprovada) produz um novo [br.com.leorvergani.escalasoc.data.parser.ScaleParseResult]
     * refletindo o novo turno — sem precisar do Emulator/listener real, só a
     * mesma função de mapeamento que `EscalaIciScheduleGateway` chama a cada
     * atualização.
     */
    @Test
    fun `mapear o mesmo turnoMes antes e depois de uma troca produz ScaleParseResult diferente`() {
        val antes = turno(mapOf("2026-08-10" to DiaEscalaIci("M", null, null, null, null)))
        val depois = turno(mapOf("2026-08-10" to DiaEscalaIci("DF", null, null, null, null)))

        val scaleAntes = EscalaIciScheduleMapper.map(antes, usuario, catalogo)
        val scaleDepois = EscalaIciScheduleMapper.map(depois, usuario, catalogo)

        val diaAntes = scaleAntes.days.single { it.date == LocalDate.of(2026, 8, 10) }
        val diaDepois = scaleDepois.days.single { it.date == LocalDate.of(2026, 8, 10) }

        assertEquals(ShiftType.MANHA, diaAntes.type)
        assertEquals(ShiftType.FOLGA, diaDepois.type)
        assertNotEquals(scaleAntes, scaleDepois)
    }
}
