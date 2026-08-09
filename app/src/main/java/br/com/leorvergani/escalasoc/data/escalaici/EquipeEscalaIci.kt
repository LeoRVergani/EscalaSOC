package br.com.leorvergani.escalasoc.data.escalaici

/**
 * Um colega da mesma equipe com o código de turno (`Dia.c`) que ele tem num
 * dia específico — bloco de montagem tanto do "Com:" do card de Hoje/Escala
 * quanto do card "Quem trabalha nesse dia" (FASE 7K-3E, seções 12-14).
 */
data class ColegaTurnoDia(
    val login: String,
    val nome: String,
    val codigo: String
)

/** Um grupo de colegas com o mesmo código de turno num dia, já rotulado pelo catálogo real da equipe. */
data class GrupoTurnoDia(
    val codigo: String,
    val descricao: String,
    val nomes: List<String>
)

/**
 * Resolve "quem trabalha nesse dia" a partir do Firebase atual — nunca de
 * `members`/`teams`/XLS local/cache legado (seção 11 do prompt da FASE 7K-3E):
 * usuários ativos da equipe (`usuarios` onde `equipeId == X`) cruzados com os
 * `turnosMes` PUBLICADA da mesma equipe/competência (`dias[data].c`).
 *
 * Módulo puro (sem Firestore) para ficar testável isoladamente, no mesmo
 * espírito de `Jornada`/`EscalaIciScheduleMapper`.
 */
object EquipeDoDia {
    /** `dataIso` (`YYYY-MM-DD`) -> todos os colegas da equipe com jornada nesse dia. */
    fun resolverPorDia(
        usuarios: List<UsuarioEscalaIci>,
        escalas: List<TurnoMesEscalaIci>
    ): Map<String, List<ColegaTurnoDia>> {
        val usuariosAtivosPorLogin = usuarios.filter { it.ativo }.associateBy { it.login }
        val porDia = mutableMapOf<String, MutableList<ColegaTurnoDia>>()
        for (escala in escalas) {
            val usuario = usuariosAtivosPorLogin[escala.login] ?: continue
            for ((dataIso, dia) in escala.dias) {
                if (dia.codigo.isBlank()) continue
                porDia.getOrPut(dataIso) { mutableListOf() }.add(
                    ColegaTurnoDia(login = usuario.login, nome = usuario.nome.ifBlank { usuario.login }, codigo = dia.codigo)
                )
            }
        }
        return porDia
    }

    /** Colegas com o mesmo código de turno nesse dia, excluindo o próprio usuário — usado no "Com:" do Hoje/Escala. */
    fun colegasMesmoTurno(
        colegasDoDia: List<ColegaTurnoDia>,
        codigo: String,
        loginAtual: String
    ): List<String> {
        return colegasDoDia
            .filter { it.codigo == codigo && it.login != loginAtual }
            .map { it.nome }
    }

    /**
     * Agrupa todos os colegas do dia por código de turno, já rotulado pelo
     * catálogo real (`tiposTurno`) — nunca por uma tabela fixa MD/M/T/N: um
     * catálogo pode ter qualquer conjunto de códigos (seção 13). Ordem: os
     * quatro turnos clássicos primeiro (quando existirem), depois o resto em
     * ordem alfabética — mesmo critério de `ORDEM_PERIODOS_GRADE`
     * (`lib/gradeMembros.ts`, Escala-ICI/main).
     */
    fun agruparPorTurno(
        colegasDoDia: List<ColegaTurnoDia>,
        catalogo: Map<String, TipoTurnoEscalaIci>
    ): List<GrupoTurnoDia> {
        val porCodigo = colegasDoDia.groupBy { it.codigo }
        val conhecidos = OrdemTurnosClassicos.filter { porCodigo.containsKey(it) }
        val restantes = porCodigo.keys
            .filterNot { it in OrdemTurnosClassicos }
            .sorted()
        return (conhecidos + restantes).map { codigo ->
            GrupoTurnoDia(
                codigo = codigo,
                descricao = catalogo[codigo]?.descricao ?: codigo,
                nomes = porCodigo.getValue(codigo).map { it.nome }
            )
        }
    }

    private val OrdemTurnosClassicos = listOf("MD", "M", "T", "N")
}
