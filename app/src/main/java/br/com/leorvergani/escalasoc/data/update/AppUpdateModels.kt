package br.com.leorvergani.escalasoc.data.update

data class AppUpdateManifest(
    val versionCode: Int,
    val versionName: String,
    val apkUrl: String,
    val changelog: String?
)

sealed interface AppUpdateResult {
    data object UpToDate : AppUpdateResult
    data class InstallStarted(val versionName: String, val changelog: String?) : AppUpdateResult
    data object UnknownSourcesPermissionRequired : AppUpdateResult
    data class Failure(val message: String) : AppUpdateResult
}
