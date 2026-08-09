package br.com.leorvergani.escalasoc.data.escalaici

/**
 * Espelha `CATALOGO_SOC` (`packages/contrato/src/catalogo.ts`, Escala-ICI/main)
 * — usado como fallback quando a equipe ainda não tem `tiposTurno` próprios
 * cadastrados no Firestore (`listarCatalogo` no original devolve isso
 * quando a consulta vem vazia). Mesmos 12 códigos, mesmos valores.
 */
val CatalogoSoc: Map<String, TipoTurnoEscalaIci> = mapOf(
    "MD" to TipoTurnoEscalaIci("MD", "Madrugada", "TRABALHO", "01:00", "07:00", 360, false, false),
    "M" to TipoTurnoEscalaIci("M", "Manhã", "TRABALHO", "07:00", "13:00", 360, false, false),
    "T" to TipoTurnoEscalaIci("T", "Tarde", "TRABALHO", "13:00", "19:00", 360, false, false),
    "N" to TipoTurnoEscalaIci("N", "Noite", "TRABALHO", "19:00", "01:00", 360, true, false),
    "X" to TipoTurnoEscalaIci("X", "Férias", "AUSENCIA", null, null, 0, false, false),
    "DF" to TipoTurnoEscalaIci("DF", "DSR - Final de Semana", "DESCANSO", null, null, 0, false, false),
    "DU" to TipoTurnoEscalaIci("DU", "DSR - Dia útil", "DESCANSO", null, null, 0, false, false),
    "BH" to TipoTurnoEscalaIci("BH", "Compensação BH", "COMPENSACAO", null, null, 0, false, false),
    "FOLGA" to TipoTurnoEscalaIci("FOLGA", "Folga - Feriado", "DESCANSO", null, null, 0, false, false),
    "AN" to TipoTurnoEscalaIci("AN", "Folga Aniversário", "DESCANSO", null, null, 0, false, false),
    "HE" to TipoTurnoEscalaIci("HE", "Hora Extra", "EXTRA", null, null, 0, false, false),
    "AFA" to TipoTurnoEscalaIci("AFA", "Afastamento Atestado", "AUSENCIA", null, null, 0, false, false)
)
