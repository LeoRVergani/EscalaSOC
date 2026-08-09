package br.com.leorvergani.escalasoc.data.escalaici

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EquipeDoDiaTest {
    private fun usuario(login: String, nome: String, ativo: Boolean = true) = UsuarioEscalaIci(
        login = login,
        nome = nome,
        email = "$login@ici.tec.br",
        cargo = "Analista",
        equipeId = "soc",
        nivelHierarquico = 10,
        turnoPadrao = "M",
        ativo = ativo,
        perfil = "ANALISTA_SOC",
        escopo = "EQUIPE"
    )

    private fun escala(login: String, dias: Map<String, DiaEscalaIci>) = TurnoMesEscalaIci(
        login = login,
        equipeId = "soc",
        competencia = "2026-08",
        periodoInicio = "2026-07-26",
        periodoFim = "2026-08-25",
        status = StatusPublicada,
        dias = dias
    )

    @Test
    fun `resolverPorDia agrupa colegas ativos por dia`() {
        val usuarios = listOf(usuario("lvergani", "Leonardo Vergani"), usuario("ataborda", "Alexandre Taborda"))
        val escalas = listOf(
            escala("lvergani", mapOf("2026-08-10" to DiaEscalaIci("M", null, null, null, null))),
            escala("ataborda", mapOf("2026-08-10" to DiaEscalaIci("T", null, null, null, null)))
        )
        val porDia = EquipeDoDia.resolverPorDia(usuarios, escalas)
        assertEquals(2, porDia.getValue("2026-08-10").size)
    }

    // F) login conhecido -> nome amigável; nome ausente -> login como fallback (seção 15/30-F da revisão 7K-3E-R2).
    @Test
    fun `resolverPorDia usa usuarios login nome quando disponivel`() {
        val usuarios = listOf(usuario("ataborda", "Alexandre Taborda"))
        val escalas = listOf(escala("ataborda", mapOf("2026-08-10" to DiaEscalaIci("T", null, null, null, null))))
        val colega = EquipeDoDia.resolverPorDia(usuarios, escalas).getValue("2026-08-10").single()
        assertEquals("Alexandre Taborda", colega.nome)
    }

    @Test
    fun `resolverPorDia cai para o login quando o nome esta em branco no Firestore`() {
        val usuarios = listOf(usuario("ataborda", nome = ""))
        val escalas = listOf(escala("ataborda", mapOf("2026-08-10" to DiaEscalaIci("T", null, null, null, null))))
        val colega = EquipeDoDia.resolverPorDia(usuarios, escalas).getValue("2026-08-10").single()
        assertEquals("ataborda", colega.nome)
    }

    @Test
    fun `resolverPorDia ignora usuario inativo`() {
        val usuarios = listOf(usuario("lvergani", "Leonardo Vergani"), usuario("inativo", "Fulano Inativo", ativo = false))
        val escalas = listOf(
            escala("lvergani", mapOf("2026-08-10" to DiaEscalaIci("M", null, null, null, null))),
            escala("inativo", mapOf("2026-08-10" to DiaEscalaIci("T", null, null, null, null)))
        )
        val porDia = EquipeDoDia.resolverPorDia(usuarios, escalas)
        assertEquals(1, porDia.getValue("2026-08-10").size)
        assertEquals("lvergani", porDia.getValue("2026-08-10").single().login)
    }

    @Test
    fun `resolverPorDia ignora dia sem codigo`() {
        val usuarios = listOf(usuario("lvergani", "Leonardo Vergani"))
        val escalas = listOf(escala("lvergani", mapOf("2026-08-10" to DiaEscalaIci("", null, null, null, null))))
        val porDia = EquipeDoDia.resolverPorDia(usuarios, escalas)
        assertTrue(porDia["2026-08-10"].orEmpty().isEmpty())
    }

    @Test
    fun `colegasMesmoTurno exclui o proprio usuario e turnos diferentes`() {
        val colegas = listOf(
            ColegaTurnoDia("lvergani", "Leonardo Vergani", "M"),
            ColegaTurnoDia("ataborda", "Alexandre Taborda", "M"),
            ColegaTurnoDia("outro", "Outro Colega", "T")
        )
        val resultado = EquipeDoDia.colegasMesmoTurno(colegas, "M", loginAtual = "lvergani")
        assertEquals(listOf("Alexandre Taborda"), resultado)
    }

    @Test
    fun `agruparPorTurno usa ordem classica MD-M-T-N e depois alfabetica`() {
        val catalogo = mapOf(
            "M" to TipoTurnoEscalaIci("M", "Manhã", "TRABALHO", "07:00", "13:00", 360, false, false),
            "T" to TipoTurnoEscalaIci("T", "Tarde", "TRABALHO", "13:00", "19:00", 360, false, false),
            "ADM" to TipoTurnoEscalaIci("ADM", "Administrativo", "TRABALHO", "08:00", "17:00", 540, false, false)
        )
        val colegas = listOf(
            ColegaTurnoDia("a", "A", "ADM"),
            ColegaTurnoDia("b", "B", "T"),
            ColegaTurnoDia("c", "C", "M")
        )
        val grupos = EquipeDoDia.agruparPorTurno(colegas, catalogo)
        assertEquals(listOf("M", "T", "ADM"), grupos.map { it.codigo })
        assertEquals("Manhã", grupos.first { it.codigo == "M" }.descricao)
    }

    @Test
    fun `agruparPorTurno usa o proprio codigo como descricao quando catalogo nao tem o codigo`() {
        val colegas = listOf(ColegaTurnoDia("a", "A", "ZZ"))
        val grupos = EquipeDoDia.agruparPorTurno(colegas, emptyMap())
        assertEquals("ZZ", grupos.single().descricao)
    }
}
