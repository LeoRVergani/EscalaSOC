package br.com.leorvergani.escalasoc.ui.trocas

import br.com.leorvergani.escalasoc.data.trocas.RotuloStatusTroca
import br.com.leorvergani.escalasoc.data.trocas.SeveridadeStatusTroca
import br.com.leorvergani.escalasoc.data.trocas.SeveridadeStatusTrocaMap
import br.com.leorvergani.escalasoc.data.trocas.StatusTroca
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val Ptbr = Locale.forLanguageTag("pt-BR")
private val DiaMesFormatter = DateTimeFormatter.ofPattern("dd 'de' MMM.", Ptbr)
private val DiaCurtoFormatter = DateTimeFormatter.ofPattern("EEE dd 'de' MMM", Ptbr)
private val DataHoraFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm", Ptbr)

fun StatusTroca.rotulo(): String = RotuloStatusTroca[this] ?: name

fun StatusTroca.severidade(): SeveridadeStatusTroca = SeveridadeStatusTrocaMap[this] ?: SeveridadeStatusTroca.NEUTRAL

/** `data` (`YYYY-MM-DD`) -> "26 de ago." — nunca lança exceção por data malformada (seção 36 da FASE 7K-3E). */
fun formatarDataTroca(dataIso: String): String {
    return runCatching { LocalDate.parse(dataIso).format(DiaMesFormatter) }.getOrDefault("Data não registrada")
}

fun formatarDataCurta(dataIso: String): String {
    return runCatching {
        LocalDate.parse(dataIso).format(DiaCurtoFormatter).replaceFirstChar { it.uppercase(Ptbr) }
    }.getOrDefault("Data não registrada")
}

/**
 * Timeline de histórico usa `em` como instant ISO-8601 (`nowIso()`); registros
 * antigos do Escala-ICI já tiveram datas inválidas nesse campo — nunca deixar
 * isso derrubar a tela (seção 36).
 */
fun formatarInstanteTroca(iso: String?): String {
    if (iso.isNullOrBlank()) return "Data não registrada"
    runCatching { return Instant.parse(iso).atZone(ZoneId.systemDefault()).format(DataHoraFormatter) }
    runCatching { return LocalDate.parse(iso).format(DiaMesFormatter) }
    return "Data não registrada"
}
