package br.com.leorvergani.escalasoc.data.demo

import android.content.Context
import br.com.leorvergani.escalasoc.data.parser.ScaleParseResult
import br.com.leorvergani.escalasoc.data.parser.ScaleWorkbookParser
import br.com.leorvergani.escalasoc.data.session.ScaleSession
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

suspend fun loadDemoScale(context: Context, selectedCollaborator: String): ScaleParseResult {
    return withContext(Dispatchers.IO) {
        val file = DemoScaleWorkbookGenerator.generate(context)
        val parsed = ScaleWorkbookParser().parse(
            file = file,
            fileName = "Escala-Demo.xlsx",
            extension = "xlsx",
            selectedCollaborator = selectedCollaborator
        )

        ScaleSession.updateParseResult(
            result = parsed,
            cachePath = file.absolutePath,
            persistedFilePath = file.absolutePath,
            originalFileName = "Escala-Demo.xlsx",
            lastImportTimestamp = System.currentTimeMillis(),
            fileSizeBytes = file.length(),
            fileExtension = "xlsx"
        )

        parsed
    }
}

