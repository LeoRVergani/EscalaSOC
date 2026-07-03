package br.com.leorvergani.escalasoc.data.admin

object AdminConfig {
    val ALLOWED_ADMIN_EMAILS = listOf(
        "lvergani@ici.tec.br"
    )

    const val ONEDRIVE_SCALE_FOLDER_PATH = "Escala"
    const val ONEDRIVE_SCALE_FOLDER_SHARED_URL =
        "https://icipr-my.sharepoint.com/:f:/r/personal/lvergani_ici_tec_br/Documents/Escala?csf=1&web=1&e=SykUYP"

    const val DROPBOX_APP_KEY = "5by0pkzt2bgx95g"
    const val DROPBOX_REDIRECT_URI = "br.com.leorvergani.escalasoc://dropbox-auth"
    const val DROPBOX_SCALE_UPLOAD_PATH = "/EscalaSOC/Escala-SOC-Controle-Atual.xls"
    const val DROPBOX_PUBLIC_SCALE_FILE_NAME = "Escala-SOC-Controle-Atual.xls"
}
