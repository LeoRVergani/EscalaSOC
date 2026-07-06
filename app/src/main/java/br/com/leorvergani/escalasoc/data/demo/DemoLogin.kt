package br.com.leorvergani.escalasoc.data.demo

import android.content.Context
import br.com.leorvergani.escalasoc.data.session.UserSession
import br.com.leorvergani.escalasoc.data.session.UserSessionStorage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

suspend fun loginAsDemoUser(context: Context, user: DemoUser) {
    withContext(Dispatchers.IO) {
        val appContext = context.applicationContext
        val storage = UserSessionStorage(appContext)

        storage.userEmail = user.email
        storage.userDisplayName = user.displayName
        UserSession.update(user.email, user.displayName)
        loadDemoScale(appContext, user.scaleName)
        loadDemoPlantao(appContext)
    }
}
