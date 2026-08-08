package br.com.leorvergani.escalasoc.data.escalaici

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class JornadaTest {
    private fun turno(competencia: String, inicio: String, fim: String): TurnoMesEscalaIci = TurnoMesEscalaIci(
        login = "lvergani",
        equipeId = "soc",
        competencia = competencia,
        periodoInicio = inicio,
        periodoFim = fim,
        status = StatusPublicada,
        dias = emptyMap()
    )

    @Test
    fun `adicionarMeses soma dentro do mesmo ano`() {
        assertEquals("2026-09", Jornada.adicionarMeses("2026-08", 1))
    }

    @Test
    fun `adicionarMeses vira o ano`() {
        assertEquals("2027-01", Jornada.adicionarMeses("2026-12", 1))
    }

    @Test
    fun `adicionarMeses aceita quantidade negativa`() {
        assertEquals("2026-07", Jornada.adicionarMeses("2026-08", -1))
    }

    @Test
    fun `dia antes do corte fica na competencia do mes corrente`() {
        assertEquals("2026-08", Jornada.competenciaOperacional("2026-08-25"))
    }

    @Test
    fun `dia do corte ja conta para o mes seguinte`() {
        assertEquals("2026-09", Jornada.competenciaOperacional("2026-08-26"))
    }

    @Test
    fun `selecionarEscalaPorData prioriza periodo que cobre a data mesmo cruzando o mes`() {
        val julho = turno("2026-08", "2026-07-26", "2026-08-25")
        val agosto = turno("2026-09", "2026-08-26", "2026-09-25")
        val selecionado = Jornada.selecionarEscalaPorData(listOf(julho, agosto), "2026-08-10")
        assertEquals(julho, selecionado)
    }

    @Test
    fun `selecionarEscalaPorData cai para competencia operacional quando nenhum periodo cobre a data`() {
        // periodoInicio/periodoFim propositalmente não cobrem 2026-08-20 (gap de
        // dados hipotético), mas a competência do documento bate com a
        // competência operacional dessa data ("2026-08", antes do corte do dia 26).
        val comGap = turno("2026-08", "2026-08-26", "2026-09-25")
        val selecionado = Jornada.selecionarEscalaPorData(listOf(comGap), "2026-08-20")
        assertEquals(comGap, selecionado)
    }

    @Test
    fun `selecionarEscalaPorData cai para a competencia mais recente como ultimo recurso`() {
        val julho = turno("2026-07", "2026-06-26", "2026-07-25")
        val agosto = turno("2026-08", "2026-07-26", "2026-08-25")
        val selecionado = Jornada.selecionarEscalaPorData(listOf(julho, agosto), "2027-01-01")
        assertEquals(agosto, selecionado)
    }

    @Test
    fun `selecionarEscalaPorData retorna nulo para lista vazia`() {
        assertNull(Jornada.selecionarEscalaPorData(emptyList(), "2026-08-10"))
    }
}
