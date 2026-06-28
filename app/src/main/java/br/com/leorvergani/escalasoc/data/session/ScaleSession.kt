package br.com.leorvergani.escalasoc.data.session

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import br.com.leorvergani.escalasoc.data.parser.ScaleParseResult

object ScaleSession {
    var lastParseResult by mutableStateOf<ScaleParseResult?>(null)
    var selectedCollaborator by mutableStateOf<String?>(null)
}
