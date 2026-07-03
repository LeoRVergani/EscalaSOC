package br.com.leorvergani.escalasoc.data.admin

import android.content.Context
import android.content.SharedPreferences
import java.io.File

class AdminStateStorage(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("escala_soc_admin_state", Context.MODE_PRIVATE)

    var adminEmail: String?
        get() = prefs.getString("adminEmail", null)
        set(value) = prefs.edit().putString("adminEmail", value).apply()

    var lastOneDriveSearchLabel: String?
        get() = prefs.getString("lastOneDriveSearchLabel", null)
        set(value) = prefs.edit().putString("lastOneDriveSearchLabel", value).apply()

    var currentMonthFound: Boolean
        get() = prefs.getBoolean("currentMonthFound", false)
        set(value) = prefs.edit().putBoolean("currentMonthFound", value).apply()

    var previousMonthFound: Boolean
        get() = prefs.getBoolean("previousMonthFound", false)
        set(value) = prefs.edit().putBoolean("previousMonthFound", value).apply()

    var selectedFileName: String?
        get() = prefs.getString("selectedFileName", null)
        set(value) = prefs.edit().putString("selectedFileName", value).apply()

    var preparedDropboxFilePath: String?
        get() = prefs.getString("preparedDropboxFilePath", null)
        set(value) = prefs.edit().putString("preparedDropboxFilePath", value).apply()

    var dropboxAccessToken: String?
        get() = prefs.getString("dropboxAccessToken", null)
        set(value) = prefs.edit().putString("dropboxAccessToken", value).apply()

    var dropboxRefreshToken: String?
        get() = prefs.getString("dropboxRefreshToken", null)
        set(value) = prefs.edit().putString("dropboxRefreshToken", value).apply()

    var dropboxTokenExpiresAt: Long
        get() = prefs.getLong("dropboxTokenExpiresAt", 0L)
        set(value) = prefs.edit().putLong("dropboxTokenExpiresAt", value).apply()

    var lastDropboxPublicationLabel: String?
        get() = prefs.getString("lastDropboxPublicationLabel", null)
        set(value) = prefs.edit().putString("lastDropboxPublicationLabel", value).apply()

    var lastDropboxEvent: String?
        get() = prefs.getString("lastDropboxEvent", null)
        set(value) = prefs.edit().putString("lastDropboxEvent", value).apply()

    fun preparedDropboxFile(): File? = preparedDropboxFilePath?.let(::File)?.takeIf { it.exists() && it.isFile }

    fun registerChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener) {
        prefs.registerOnSharedPreferenceChangeListener(listener)
    }

    fun unregisterChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener) {
        prefs.unregisterOnSharedPreferenceChangeListener(listener)
    }

    fun clearAdmin() {
        prefs.edit()
            .remove("adminEmail")
            .remove("lastOneDriveSearchLabel")
            .remove("currentMonthFound")
            .remove("previousMonthFound")
            .remove("selectedFileName")
            .remove("preparedDropboxFilePath")
            .remove("dropboxAccessToken")
            .remove("dropboxRefreshToken")
            .remove("dropboxTokenExpiresAt")
            .remove("lastDropboxPublicationLabel")
            .remove("lastDropboxEvent")
            .apply()
    }
}
