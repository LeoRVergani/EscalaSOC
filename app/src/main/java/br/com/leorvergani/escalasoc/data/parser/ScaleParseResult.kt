package br.com.leorvergani.escalasoc.data.parser

import br.com.leorvergani.escalasoc.data.escalaici.GrupoTurnoDia
import br.com.leorvergani.escalasoc.domain.model.ShiftDay
import java.time.LocalDate

data class ScaleParseResult(
    val fileName: String,
    val periodStart: LocalDate?,
    val periodEnd: LocalDate?,
    val sheetNames: List<String>,
    val collaborators: List<String>,
    val selectedCollaborator: String?,
    val days: List<ShiftDay>,
    val warnings: List<String>,
    val errors: List<String>,
    val hasEscalaSheet: Boolean,
    val hasEscalistasSheet: Boolean,
    /**
     * "Quem trabalha nesse dia" a partir do Firebase atual (`usuarios` +
     * `turnosMes` PUBLICADA da equipe) — só preenchido pelo caminho novo
     * (`EscalaIciScheduleMapper`); vazio para escalas locais/XLS, que
     * continuam sem esse dado (comportamento inalterado).
     */
    val teamRosterByDate: Map<LocalDate, List<GrupoTurnoDia>> = emptyMap()
)
