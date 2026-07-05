package br.com.leorvergani.escalasoc.data.session

import android.content.Context

class UserSessionStorage(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("escala_soc_user_session", Context.MODE_PRIVATE)

    var userEmail: String?
        get() = prefs.getString("userEmail", null)
        set(value) = prefs.edit().putString("userEmail", value).apply()

    var userDisplayName: String?
        get() = prefs.getString("userDisplayName", null)
        set(value) = prefs.edit().putString("userDisplayName", value).apply()

    fun clear() {
        prefs.edit()
            .remove("userEmail")
            .remove("userDisplayName")
            .apply()
    }
}
