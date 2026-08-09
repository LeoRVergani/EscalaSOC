package br.com.leorvergani.escalasoc.data.escalaici

import br.com.leorvergani.escalasoc.data.parser.ScaleParseResult
import br.com.leorvergani.escalasoc.domain.model.ShiftDay
import br.com.leorvergani.escalasoc.domain.model.ShiftType
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

/**
 * Converte `TurnoMesEscalaIci` + catálogo de `tiposTurno` num `ScaleParseResult`
 * do EscalaSOC — Hoje/Escala continuam consumindo o mesmo tipo de sempre, só
 * que agora alimentado pelo contrato real do Escala-ICI em vez do parser
 * XLS/coleções legadas. Tabela código→[ShiftType] portada de
 * `EscalaICI-KMP-Lab/.../EscalaIciScheduleMapper.kt` (FASE 15, validada) —
 * os códigos batem exatamente com os já usados por [ShiftType] no EscalaSOC.
 */
object EscalaIciScheduleMapper {
    fun map(
        turnoMes: TurnoMesEscalaIci,
        usuario: UsuarioEscalaIci,
        catalogo: Map<String, TipoTurnoEscalaIci>,
        colegasPorDia: Map<String, List<ColegaTurnoDia>> = emptyMap()
    ): ScaleParseResult {
        val days = turnoMes.dias.entries
            .sortedBy { it.key }
            .mapNotNull { (dataIso, dia) -> buildShiftDay(dataIso, dia, catalogo, colegasPorDia, usuario.login) }
        val teamRosterByDate = colegasPorDia.entries
            .mapNotNull { (dataIso, colegas) ->
                val date = runCatching { LocalDate.parse(dataIso) }.getOrNull() ?: return@mapNotNull null
                date to EquipeDoDia.agruparPorTurno(colegas, catalogo)
            }
            .toMap()

        return ScaleParseResult(
            fileName = "escalaici:${turnoMes.equipeId}:${turnoMes.competencia}",
            periodStart = runCatching { LocalDate.parse(turnoMes.periodoInicio) }.getOrNull(),
            periodEnd = runCatching { LocalDate.parse(turnoMes.periodoFim) }.getOrNull(),
            sheetNames = emptyList(),
            collaborators = listOf(usuario.nome).filter { it.isNotBlank() },
            selectedCollaborator = usuario.nome.takeIf { it.isNotBlank() } ?: usuario.login,
            days = days,
            warnings = emptyList(),
            errors = emptyList(),
            hasEscalaSheet = true,
            hasEscalistasSheet = true,
            teamRosterByDate = teamRosterByDate
        )
    }

    private fun buildShiftDay(
        dataIso: String,
        dia: DiaEscalaIci,
        catalogo: Map<String, TipoTurnoEscalaIci>,
        colegasPorDia: Map<String, List<ColegaTurnoDia>>,
        loginAtual: String
    ): ShiftDay? {
        val date = runCatching { LocalDate.parse(dataIso) }.getOrNull() ?: return null
        val tipo = catalogo[dia.codigo]
        val type = shiftTypeFor(dia.codigo, tipo?.categoria)
        val startTime = dia.horaInicio ?: tipo?.horaInicio
        val endTime = dia.horaFim ?: tipo?.horaFim
        val teamMembers = EquipeDoDia.colegasMesmoTurno(
            colegasDoDia = colegasPorDia[dataIso].orEmpty(),
            codigo = dia.codigo,
            loginAtual = loginAtual
        )
        return ShiftDay(
            date = date,
            dayOfWeek = date.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.forLanguageTag("pt-BR")),
            type = type,
            label = tipo?.descricao ?: dia.codigo,
            startTime = startTime,
            endTime = endTime,
            crossesMidnight = dia.viraDia ?: tipo?.viraDia ?: type.crossesMidnightByDefault,
            teamMembers = teamMembers,
            isRealData = true,
            sourceCode = dia.codigo
        )
    }

    /**
     * Mapeamento fixo código/categoria → [ShiftType] existente — mesmo
     * compromisso documentado no KMP-Lab. Exposta (não `private`) para a UI
     * reaproveitar a mesma resolução visual (cor/ícone) em "Quem trabalha
     * nesse dia" em vez de uma segunda tabela paralela (seção 14 da revisão
     * 7K-3E-R2) — usar SÓ para fins visuais, nunca para decidir elegibilidade
     * de Trocas (isso continua sendo `catalogo[codigo].categoria` direto).
     */
    fun shiftTypeFor(codigo: String, categoria: String?): ShiftType = when (codigo.uppercase()) {
        "MD" -> ShiftType.MADRUGADA
        "M" -> ShiftType.MANHA
        "T" -> ShiftType.TARDE
        "N" -> ShiftType.NOITE
        "X" -> ShiftType.FERIAS
        "DF", "DU", "FOLGA" -> ShiftType.FOLGA
        "BH" -> ShiftType.BH
        "AN" -> ShiftType.ANIVERSARIO
        "HE" -> ShiftType.HORA_EXTRA
        "AFA" -> ShiftType.AFASTAMENTO
        else -> when (categoria) {
            "TRABALHO", "PLANTAO" -> ShiftType.INDEFINIDO
            "EXTRA" -> ShiftType.HORA_EXTRA
            "DESCANSO" -> ShiftType.FOLGA
            "COMPENSACAO" -> ShiftType.BH
            "AUSENCIA" -> ShiftType.AFASTAMENTO
            else -> ShiftType.INDEFINIDO
        }
    }
}
