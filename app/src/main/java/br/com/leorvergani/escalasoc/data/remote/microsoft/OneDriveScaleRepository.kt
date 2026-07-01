package br.com.leorvergani.escalasoc.data.remote.microsoft

import android.content.Context
import java.io.File

class OneDriveScaleRepository(context: Context) {
    private val appContext = context.applicationContext
    private val graphClient = MicrosoftGraphClient()

    fun search(accessToken: String): OneDriveScaleSearchResult = graphClient.searchScaleFiles(accessToken)

    fun download(accessToken: String, file: GraphDriveFile): File {
        val safeName = file.name.replace(Regex("[^A-Za-z0-9._-]"), "_")
        val target = File(File(appContext.cacheDir, "onedrive_scales"), safeName)
        return graphClient.download(accessToken, file, target)
    }
}
