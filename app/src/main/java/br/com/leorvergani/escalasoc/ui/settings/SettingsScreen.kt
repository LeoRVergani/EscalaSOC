package br.com.leorvergani.escalasoc.ui.settings

import android.app.Activity
import android.app.TimePickerDialog
import android.content.Context
import android.content.ContextWrapper
import android.content.SharedPreferences
import android.os.Handler
import android.os.Looper
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Rule
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import br.com.leorvergani.escalasoc.BuildConfig
import br.com.leorvergani.escalasoc.data.admin.AdminConfig
import br.com.leorvergani.escalasoc.data.admin.AdminDropboxRepository
import br.com.leorvergani.escalasoc.data.admin.AdminOneDriveRepository
import br.com.leorvergani.escalasoc.data.admin.AdminStateStorage
import br.com.leorvergani.escalasoc.data.demo.DemoUser
import br.com.leorvergani.escalasoc.data.demo.createOrUpdateDemoTeam
import br.com.leorvergani.escalasoc.data.demo.loginAsDemoUser
import br.com.leorvergani.escalasoc.data.notifications.NotificationPreferences
import br.com.leorvergani.escalasoc.data.notifications.PauseWindow
import br.com.leorvergani.escalasoc.data.notifications.getPauseWindow
import br.com.leorvergani.escalasoc.data.notifications.getShiftNotificationTime
import br.com.leorvergani.escalasoc.data.notifications.isPauseTimeAllowed
import br.com.leorvergani.escalasoc.data.notifications.offsetMinutesToPauseTime
import br.com.leorvergani.escalasoc.data.notifications.pauseTimeToOffsetMinutes
import br.com.leorvergani.escalasoc.data.notifications.scheduleFor
import br.com.leorvergani.escalasoc.data.notifications.suggestedPauseTimes
import br.com.leorvergani.escalasoc.data.notifications.NotificationScheduler
import br.com.leorvergani.escalasoc.data.notifications.NotificationSettings
import br.com.leorvergani.escalasoc.data.notifications.PauseWindowShiftTypes
import br.com.leorvergani.escalasoc.data.session.LoggedScheduleSyncCoordinator
import br.com.leorvergani.escalasoc.data.session.ScaleSession
import br.com.leorvergani.escalasoc.data.session.UserSession
import br.com.leorvergani.escalasoc.data.session.UserSessionStorage
import br.com.leorvergani.escalasoc.data.remote.microsoft.MicrosoftAuthManager
import br.com.leorvergani.escalasoc.data.remote.microsoft.MicrosoftGraphClient
import br.com.leorvergani.escalasoc.data.update.AppUpdateManager
import br.com.leorvergani.escalasoc.data.update.AppUpdateResult
import br.com.leorvergani.escalasoc.data.session.ScaleSessionCoordinator
import br.com.leorvergani.escalasoc.data.session.validCollaborators
import br.com.leorvergani.escalasoc.domain.model.ShiftDay
import br.com.leorvergani.escalasoc.domain.model.ShiftType
import br.com.leorvergani.escalasoc.domain.usecase.GenerateScaleAlertsUseCase
import br.com.leorvergani.escalasoc.ui.components.CollaboratorChip
import br.com.leorvergani.escalasoc.ui.components.CollaboratorAvatar
import br.com.leorvergani.escalasoc.ui.components.PremiumHeader
import br.com.leorvergani.escalasoc.ui.components.ScreenContainer
import br.com.leorvergani.escalasoc.ui.components.SectionHeader
import br.com.leorvergani.escalasoc.ui.components.SocCard
import br.com.leorvergani.escalasoc.ui.theme.AlertCritical
import br.com.leorvergani.escalasoc.ui.theme.AlertWarning
import br.com.leorvergani.escalasoc.ui.theme.PremiumShapes
import br.com.leorvergani.escalasoc.ui.theme.SocOnSurface
import br.com.leorvergani.escalasoc.ui.theme.SocOnSurfaceVariant
import br.com.leorvergani.escalasoc.ui.theme.SocPrimary
import br.com.leorvergani.escalasoc.ui.theme.SocSurface
import br.com.leorvergani.escalasoc.ui.theme.SocSurfaceElevated
import br.com.leorvergani.escalasoc.ui.theme.SocTertiary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.Normalizer
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun SettingsScreen(
    onOpenPlantao: () -> Unit = {},
    onOpenImport: () -> Unit = {},
    onOpenFirebaseImport: () -> Unit = {}
) {
    val globalScheduleState = LoggedScheduleSyncCoordinator.state
    val localResult = ScaleSession.lastParseResult
    val result = globalScheduleState.scale ?: localResult
    val selectedCollaborator = globalScheduleState.scaleName ?: ScaleSession.selectedCollaborator
    val profileSource = if (globalScheduleState.scale != null) {
        "Escala sincronizada do Firebase"
    } else {
        "Escala salva no dispositivo"
    }
    val context = LocalContext.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val coordinator = remember(context) { ScaleSessionCoordinator(context) }
    val updateManager = remember(context) { AppUpdateManager(context) }
    val notificationPreferences = remember(context) { NotificationPreferences(context.applicationContext) }
    val notificationScheduler = remember(context) { NotificationScheduler(context.applicationContext) }
    var notificationSettings by remember { mutableStateOf(notificationPreferences.load()) }
    var updateMessage by remember { mutableStateOf("") }
    val nextShift = result?.days?.sortedBy { it.date }?.firstOrNull { !it.date.isBefore(LocalDate.now()) && it.type.isWorkShift }
        ?: result?.days?.sortedBy { it.date }?.firstOrNull { it.type.isWorkShift }
    val todayShift = result?.days?.firstOrNull { it.date == LocalDate.now() && it.type.isWorkShift }
    val referenceShift = todayShift ?: nextShift

    fun updateNotificationSettings(settings: NotificationSettings) {
        notificationSettings = settings
        notificationPreferences.save(settings)
        notificationScheduler.reschedule(result)
    }

    ScreenContainer {
        PremiumHeader(onOpenPlantao = onOpenPlantao)
        SectionHeader("Perfil")

        if (result == null) {
            SocCard(containerColor = SocSurfaceElevated) {
                Text("Nenhuma escala processada", color = SocOnSurface, style = MaterialTheme.typography.titleMedium)
                Text("Importe uma planilha para carregar sua escala.", color = SocOnSurfaceVariant)
            }
        } else {
            val worked = result.days.count { it.type.isWorkShift }
            val rest = result.days.size - worked
            val hours = worked * 6
            val criticalAlerts = GenerateScaleAlertsUseCase()(result).count { it.severity.name == "CRITICO" }

            SocCard(borderColor = SocPrimary.copy(alpha = 0.34f), containerColor = SocSurface.copy(alpha = 0.88f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CollaboratorAvatar(
                        initials = result.selectedCollaborator.initials(),
                        modifier = Modifier.size(52.dp)
                    )
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Perfil selecionado", color = SocOnSurfaceVariant, style = MaterialTheme.typography.labelMedium)
                        Text(result.selectedCollaborator.orEmpty(), color = SocOnSurface, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(profileSource, color = SocTertiary, style = MaterialTheme.typography.labelMedium)
                    }
                }
                Text("Período: ${result.periodStart} a ${result.periodEnd}", color = SocOnSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                Text("Fonte: ${result.fileName}", color = SocOnSurfaceVariant, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }

            IdentifiedCollaboratorCard()

            SocCard(borderColor = SocPrimary.copy(alpha = 0.25f)) {
                Text("Resumo do perfil", color = SocOnSurface, style = MaterialTheme.typography.titleMedium)
                ProfileMetricsRow(worked = worked, rest = rest, hours = hours)
                Text("Alertas críticos: $criticalAlerts", color = SocOnSurfaceVariant, style = MaterialTheme.typography.bodySmall)
            }

        }


        SectionHeader("Conta corporativa")
        UserMicrosoftAccountCard()

        SectionHeader("Notificações")
        NotificationSettingsCard(
            settings = notificationSettings,
            selectedCollaborator = selectedCollaborator,
            referenceShift = referenceShift,
            isToday = todayShift != null,
            onSettingsChange = { updateNotificationSettings(it) },
            onReschedule = { notificationScheduler.reschedule(result) }
        )
        PauseSettingsCard(
            settings = notificationSettings,
            selectedCollaborator = selectedCollaborator,
            referenceShift = referenceShift,
            isToday = todayShift != null,
            onSettingsChange = { updateNotificationSettings(it) }
        )
        NotificationSummaryCard(
            settings = notificationSettings,
            referenceShift = referenceShift,
            isToday = todayShift != null
        )

        SectionHeader("Aplicativo")
        AppUpdateCard(
            message = updateMessage,
            onUpdate = {
                updateMessage = "Verificando atualização..."
                scope.launch {
                    val result = withContext(Dispatchers.IO) { updateManager.checkDownloadAndInstall() }
                    updateMessage = when (result) {
                        AppUpdateResult.UpToDate -> "Você já está usando a versão mais recente."
                        is AppUpdateResult.InstallStarted -> buildString {
                            append("Nova versão disponível: v${result.versionName}")
                            result.changelog?.let { append(". $it") }
                        }
                        AppUpdateResult.UnknownSourcesPermissionRequired -> "Permita instalar atualizações deste app e tente novamente."
                        is AppUpdateResult.Failure -> result.message
                    }
                }
            }
        )
    }
}

@Composable
private fun IdentifiedCollaboratorCard() {
    val collaborator = ScaleSession.selectedCollaborator?.takeIf { it.isNotBlank() }

    SocCard(borderColor = SocPrimary.copy(alpha = 0.25f), containerColor = SocSurfaceElevated.copy(alpha = 0.88f)) {
        Text("Identidade da escala", color = SocOnSurface, style = MaterialTheme.typography.titleMedium)
        if (collaborator == null) {
            Text(
                "Não encontramos sua escala para esta conta. Verifique se seu usuário está cadastrado no time SOC.",
                color = AlertCritical,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold
            )
        } else {
            Text(
                "Colaborador identificado: $collaborator",
                color = SocOnSurfaceVariant,
                style = MaterialTheme.typography.bodySmall,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun DemoModeCard() {
    if (!BuildConfig.DEBUG) return

    val context = LocalContext.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    var message by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }

    fun login(user: DemoUser) {
        if (loading) return
        message = "Carregando perfil demo..."
        loading = true
        scope.launch {
            runCatching {
                loginAsDemoUser(context.applicationContext, user)
            }.onSuccess {
                message = "Perfil demo carregado: ${user.displayName}."
            }.onFailure {
                message = "Não foi possível carregar o perfil demo."
            }
            loading = false
        }
    }

    fun updateTeam() {
        if (loading) return
        message = "Atualizando time demo..."
        loading = true
        scope.launch {
            createOrUpdateDemoTeam()
                .onSuccess { message = "Time demo atualizado." }
                .onFailure { message = "Não foi possível atualizar o time demo." }
            loading = false
        }
    }

    SocCard(borderColor = SocPrimary.copy(alpha = 0.25f), containerColor = SocSurfaceElevated.copy(alpha = 0.88f)) {
        Text("Modo demo", color = SocOnSurface, style = MaterialTheme.typography.titleMedium)
        Text("Dados fake, somente debug.", color = SocOnSurfaceVariant, style = MaterialTheme.typography.bodySmall)
        if (message.isNotBlank()) {
            Text(message, color = SocOnSurfaceVariant, style = MaterialTheme.typography.bodySmall)
        }

        if (!UserSession.isLoggedIn) {
            TextButton(enabled = !loading, onClick = { login(DemoUser.REQUESTER) }) {
                Text("Entrar como Teste SOC A", color = if (loading) SocOnSurfaceVariant else SocPrimary)
            }
            TextButton(enabled = !loading, onClick = { login(DemoUser.TARGET) }) {
                Text("Entrar como Teste SOC B", color = if (loading) SocOnSurfaceVariant else SocPrimary)
            }
            TextButton(enabled = !loading, onClick = { login(DemoUser.APPROVER) }) {
                Text("Entrar como Aprovador SOC", color = if (loading) SocOnSurfaceVariant else SocPrimary)
            }
        } else {
            Text(
                "Saia da conta em \"Conta corporativa\" para trocar de perfil demo.",
                color = SocOnSurfaceVariant,
                style = MaterialTheme.typography.bodySmall
            )
        }
        TextButton(enabled = !loading, onClick = { updateTeam() }) {
            Text("Criar/atualizar time demo", color = if (loading) SocOnSurfaceVariant else SocPrimary)
        }
    }
}

/**
 * "Importar" saiu da navegação principal (virou a aba "Trocas", FASE 7K-3E) —
 * a funcionalidade continua intacta (parser XLS, armazenamento local,
 * Dropbox/OneDrive), só o ponto de entrada muda para cá.
 */
@Composable
private fun ImportScaleEntryCard(onOpenImport: () -> Unit) {
    SocCard(borderColor = SocPrimary.copy(alpha = 0.25f)) {
        Text("Importar escala", color = SocOnSurface, style = MaterialTheme.typography.titleMedium)
        Text(
            "Importe uma planilha de escala manualmente a partir de um arquivo local.",
            color = SocOnSurfaceVariant,
            style = MaterialTheme.typography.bodySmall
        )
        TextButton(onClick = onOpenImport) {
            Text("Abrir importação", color = SocPrimary)
        }
    }
}

@Composable
private fun UserMicrosoftAccountCard() {
    val context = LocalContext.current
    val activity = context.findActivity()
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val storage = remember(context) { UserSessionStorage(context.applicationContext) }
    var message by remember { mutableStateOf("") }
    val userEmail = UserSession.userEmail.orEmpty()
    val userDisplayName = UserSession.userDisplayName.orEmpty()

    LaunchedEffect(storage) {
        UserSession.restore(storage)
    }

    SocCard(borderColor = SocTertiary.copy(alpha = 0.25f)) {
        Text("Conta corporativa", color = SocOnSurface, style = MaterialTheme.typography.titleMedium)
        if (UserSession.isLoggedIn) {
            Text("Conta conectada.", color = SocTertiary, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
            if (userDisplayName.isNotBlank()) {
                Text(userDisplayName, color = SocOnSurface, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Text(userEmail, color = SocOnSurfaceVariant, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (message.isNotBlank()) Text(message, color = SocOnSurfaceVariant, style = MaterialTheme.typography.bodySmall)
            TextButton(
                onClick = {
                    if (activity == null) {
                        message = "Não foi possível sair da conta neste momento."
                        return@TextButton
                    }
                    message = "Saindo da conta..."
                    scope.launch {
                        withContext(Dispatchers.IO) {
                            runCatching { MicrosoftAuthManager(activity).signOut() }
                            storage.clear()
                        }
                        UserSession.clear()
                        message = "Conta desconectada."
                    }
                }
            ) { Text("Sair da conta", color = SocPrimary) }
        } else {
            Text("Entre para identificar seu usuário no app.", color = SocOnSurfaceVariant, style = MaterialTheme.typography.bodySmall)
            if (message.isNotBlank()) Text(message, color = SocOnSurfaceVariant, style = MaterialTheme.typography.bodySmall)
            TextButton(
                onClick = {
                    if (activity == null) {
                        message = "Não foi possível abrir o login Microsoft."
                        return@TextButton
                    }
                    message = "Abrindo login Microsoft..."
                    scope.launch {
                        val loginResult = withContext(Dispatchers.IO) {
                            runCatching {
                                val auth = MicrosoftAuthManager(activity)
                                val account = auth.identitySignIn()
                                val token = auth.getGraphAccessTokenForCurrentAccount(MicrosoftAuthManager.IdentityScopes)
                                val graphAccount = runCatching { MicrosoftGraphClient().me(token) }.getOrNull()
                                val email = (graphAccount?.username ?: account.username).orEmpty().trim().lowercase()
                                val displayName = (graphAccount?.displayName ?: account.displayName).orEmpty().trim()
                                if (email.isBlank()) {
                                    UserLoginResult(null, null, "Não foi possível identificar a conta.")
                                } else {
                                    storage.userEmail = email
                                    storage.userDisplayName = displayName.takeIf { it.isNotBlank() }
                                    UserLoginResult(email, displayName.takeIf { it.isNotBlank() }, "Conta conectada.")
                                }
                            }.getOrElse {
                                UserLoginResult(null, null, "Não foi possível conectar a conta.")
                            }
                        }
                        if (loginResult.email != null) {
                            UserSession.update(loginResult.email, loginResult.displayName)
                            val associated = associateMicrosoftUserWithScale(loginResult.email, loginResult.displayName)
                            message = if (associated != null) {
                                "${loginResult.message} Analista associado: $associated."
                            } else {
                                "${loginResult.message} Verifique se seu usuário está cadastrado no time SOC."
                            }
                        } else {
                            message = loginResult.message
                        }
                    }
                }
            ) { Text("Entrar com conta corporativa", color = SocPrimary) }
        }
    }
}

private data class UserLoginResult(
    val email: String?,
    val displayName: String?,
    val message: String
)

private fun associateMicrosoftUserWithScale(email: String, displayName: String?): String? {
    val collaborators = ScaleSession.lastParseResult?.validCollaborators().orEmpty()
    if (collaborators.isEmpty()) return null

    val probes = buildSet {
        add(email.normalizedIdentity())
        email.substringBefore('@').takeIf { it.isNotBlank() }?.let { add(it.normalizedIdentity()) }
        displayName?.takeIf { it.isNotBlank() }?.let { add(it.normalizedIdentity()) }
    }.filter { it.isNotBlank() }

    val matches = collaborators
        .filter { collaborator -> collaborator.normalizedIdentity() in probes }
        .distinct()

    return matches.singleOrNull()?.also { ScaleSession.selectedCollaborator = it }
}

private fun String.normalizedIdentity(): String {
    val withoutAccents = Normalizer.normalize(trim(), Normalizer.Form.NFD)
        .replace(Regex("\\p{Mn}+"), "")
    return withoutAccents
        .lowercase()
        .replace(Regex("\\s+"), "")
}

@Composable
private fun AdminScaleCard(onOpenFirebaseImport: () -> Unit) {
    val context = LocalContext.current
    val activity = context.findActivity()
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val state = remember(context) { AdminStateStorage(context.applicationContext) }
    val dropbox = remember(context) { AdminDropboxRepository(context.applicationContext) }
    val mainHandler = remember { Handler(Looper.getMainLooper()) }
    var adminEmail by remember { mutableStateOf(state.adminEmail.orEmpty()) }
    var message by remember { mutableStateOf("") }
    var currentFound by remember { mutableStateOf(state.currentMonthFound) }
    var previousFound by remember { mutableStateOf(state.previousMonthFound) }
    var selectedFile by remember { mutableStateOf(state.selectedFileName.orEmpty()) }
    var lastSearch by remember { mutableStateOf(state.lastOneDriveSearchLabel.orEmpty()) }
    var preparedFilePath by remember { mutableStateOf(state.preparedDropboxFilePath.orEmpty()) }
    var dropboxConnected by remember { mutableStateOf(dropbox.status().connected) }
    var lastPublication by remember { mutableStateOf(dropbox.status().lastPublicationLabel.orEmpty()) }
    var lastDropboxEvent by remember { mutableStateOf(state.lastDropboxEvent.orEmpty()) }
    val authorized = adminEmail.isNotBlank()

    fun refreshAdminState() {
        adminEmail = state.adminEmail.orEmpty()
        currentFound = state.currentMonthFound
        previousFound = state.previousMonthFound
        selectedFile = state.selectedFileName.orEmpty()
        lastSearch = state.lastOneDriveSearchLabel.orEmpty()
        preparedFilePath = state.preparedDropboxFilePath.orEmpty()
        val status = dropbox.status()
        dropboxConnected = status.connected
        lastPublication = status.lastPublicationLabel.orEmpty()
        lastDropboxEvent = state.lastDropboxEvent.orEmpty()
    }

    LaunchedEffect(Unit) {
        refreshAdminState()
    }

    DisposableEffect(state, dropbox) {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ ->
            mainHandler.post { refreshAdminState() }
        }
        state.registerChangeListener(listener)
        onDispose {
            state.unregisterChangeListener(listener)
        }
    }

    SocCard(borderColor = SocPrimary.copy(alpha = 0.22f)) {
        Text("Administração da escala", color = SocOnSurface, style = MaterialTheme.typography.titleMedium)
        if (!authorized) {
            if (message.isNotBlank()) Text(message, color = SocOnSurfaceVariant, style = MaterialTheme.typography.bodySmall)
            TextButton(
                onClick = {
                    if (activity == null) {
                        message = "Não foi possível abrir o login Microsoft."
                        return@TextButton
                    }
                    message = "Abrindo login Microsoft..."
                    scope.launch {
                        val resultMessage = withContext(Dispatchers.IO) {
                            runCatching {
                                val auth = MicrosoftAuthManager(activity)
                                val account = auth.adminSignIn()
                                val token = auth.adminAccessToken()
                                val graphAccount = runCatching { MicrosoftGraphClient().me(token) }.getOrNull()
                                val email = (graphAccount?.username ?: account.username).orEmpty().lowercase()
                                if (email.isBlank()) {
                                    "Não foi possível validar a conta ADM." to ""
                                } else if (AdminConfig.ALLOWED_ADMIN_EMAILS.any { it.lowercase() == email }) {
                                    state.adminEmail = email
                                    "Modo ADM liberado." to email
                                } else {
                                    "Esta conta não possui permissão de administrador." to ""
                                }
                            }.getOrElse { error ->
                                (error.message ?: "Não foi possível validar a conta ADM.") to ""
                            }
                        }
                        message = resultMessage.first
                        adminEmail = resultMessage.second
                    }
                }
            ) { Text("Entrar como ADM", color = SocPrimary) }
        } else {
            Text("Modo ADM liberado.", color = SocTertiary, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
            Text("Conta ADM: $adminEmail", color = SocOnSurfaceVariant, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("OneDrive ADM: conectado", color = SocOnSurfaceVariant, style = MaterialTheme.typography.bodySmall)
            Text("Dropbox ADM: ${if (dropboxConnected) "conectado" else "desconectado"}", color = SocOnSurfaceVariant, style = MaterialTheme.typography.bodySmall)
            Text("Mês atual: ${if (currentFound) "encontrado" else "não encontrado"}", color = SocOnSurfaceVariant, style = MaterialTheme.typography.bodySmall)
            Text("Mês anterior: ${if (previousFound) "encontrado" else "não encontrado"}", color = SocOnSurfaceVariant, style = MaterialTheme.typography.bodySmall)
            if (selectedFile.isNotBlank()) Text("Arquivo selecionado: $selectedFile", color = SocOnSurfaceVariant, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (lastSearch.isNotBlank()) Text("Última busca OneDrive: $lastSearch", color = SocOnSurfaceVariant, style = MaterialTheme.typography.bodySmall)
            if (lastPublication.isNotBlank()) Text("Última publicação Dropbox: $lastPublication", color = SocOnSurfaceVariant, style = MaterialTheme.typography.bodySmall)
            if (lastDropboxEvent.isNotBlank()) Text("Último evento Dropbox: $lastDropboxEvent", color = SocOnSurfaceVariant, style = MaterialTheme.typography.bodySmall)
            if (message.isNotBlank()) Text(message, color = SocOnSurfaceVariant, style = MaterialTheme.typography.bodySmall)

            TextButton(onClick = onOpenFirebaseImport) {
                Text("Importação Firebase", color = SocPrimary)
            }

            TextButton(onClick = {
                if (activity == null) {
                    message = "Função disponível apenas para administrador."
                    return@TextButton
                }
                message = "Buscando escala no OneDrive ADM..."
                scope.launch {
                    val result = withContext(Dispatchers.IO) {
                        runCatching {
                            val token = MicrosoftAuthManager(activity).adminAccessToken()
                            AdminOneDriveRepository(context).importCurrentMonthScale(token)
                        }.getOrElse { error ->
                            br.com.leorvergani.escalasoc.data.admin.AdminOneDriveImportResult(false, error.message ?: "Falha ao buscar escala no OneDrive ADM.", false, false, null, null, "")
                        }
                    }
                    currentFound = result.currentMonthFound
                    previousFound = result.previousMonthFound
                    selectedFile = result.selectedFileName.orEmpty()
                    lastSearch = result.lastSearchLabel
                    preparedFilePath = result.preparedDropboxFile?.absolutePath.orEmpty()
                    message = result.message
                }
            }) { Text("Buscar escala no OneDrive ADM", color = SocPrimary) }

            TextButton(onClick = {
                runCatching { context.startActivity(dropbox.buildAuthIntent()) }
                    .onSuccess { message = "Conclua a conexão Dropbox no navegador e volte ao app." }
                    .onFailure { message = it.message ?: "Não foi possível conectar Dropbox ADM." }
                dropboxConnected = dropbox.status().connected
                lastDropboxEvent = state.lastDropboxEvent.orEmpty()
            }) { Text("Conectar Dropbox ADM", color = SocPrimary) }

            TextButton(
                enabled = preparedFilePath.isNotBlank() && dropboxConnected,
                onClick = {
                    message = "Publicando escala no Dropbox..."
                    scope.launch {
                        val publishMessage = withContext(Dispatchers.IO) {
                            runCatching { dropbox.uploadPreparedScale(java.io.File(preparedFilePath)) }
                                .getOrElse { "Não foi possível publicar a escala no Dropbox." }
                        }
                        message = publishMessage
                        dropboxConnected = dropbox.status().connected
                        lastPublication = dropbox.status().lastPublicationLabel.orEmpty()
                        lastDropboxEvent = state.lastDropboxEvent.orEmpty()
                    }
                }
            ) { Text("Publicar escala no Dropbox", color = if (preparedFilePath.isNotBlank() && dropboxConnected) SocPrimary else SocOnSurfaceVariant) }

            TextButton(onClick = {
                scope.launch {
                    withContext(Dispatchers.IO) {
                        runCatching { activity?.let { MicrosoftAuthManager(it).signOut() } }
                        state.clearAdmin()
                    }
                    adminEmail = ""
                    message = ""
                    currentFound = false
                    previousFound = false
                    selectedFile = ""
                    lastSearch = ""
                    preparedFilePath = ""
                    dropboxConnected = false
                    lastPublication = ""
                    lastDropboxEvent = ""
                }
            }) { Text("Sair do modo ADM", color = SocPrimary) }
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Composable
private fun AppUpdateCard(message: String, onUpdate: () -> Unit) {
    SocCard(borderColor = SocPrimary.copy(alpha = 0.25f)) {
        Text("Aplicativo", color = SocOnSurface, style = MaterialTheme.typography.titleMedium)
        Text("Versão atual: ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})", color = SocOnSurfaceVariant, style = MaterialTheme.typography.bodySmall)
        if (message.isNotBlank()) {
            Text(message, color = SocOnSurfaceVariant, style = MaterialTheme.typography.bodySmall)
        }
        TextButton(onClick = onUpdate) {
            Text("Atualizar aplicativo", color = SocPrimary)
        }
    }
}

private val shiftStartOptions = listOf(0 to "No horário", 5 to "5 min antes", 10 to "10 min antes", 15 to "15 min antes", 30 to "30 min antes", 60 to "1h antes")

private fun minutesBeforeShiftLabel(minutes: Int): String {
    return shiftStartOptions.firstOrNull { it.first == minutes }?.second ?: "$minutes min antes"
}

private fun ShiftDay.startLocalTime(): LocalTime? = startTime?.let { runCatching { LocalTime.parse(it) }.getOrNull() }

@Composable
private fun NotificationSettingsCard(
    settings: NotificationSettings,
    selectedCollaborator: String?,
    referenceShift: ShiftDay?,
    isToday: Boolean,
    onSettingsChange: (NotificationSettings) -> Unit,
    onReschedule: () -> Unit
) {
    val referenceStart = referenceShift?.startLocalTime() ?: LocalTime.of(7, 0)
    val referenceLabel = referenceShift?.type?.label ?: "Manhã"

    SocCard(borderColor = SocPrimary.copy(alpha = 0.30f), containerColor = SocSurfaceElevated.copy(alpha = 0.88f)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon(Icons.Default.Notifications, contentDescription = null, tint = SocPrimary, modifier = Modifier.size(22.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("Notificações", color = SocOnSurface, style = MaterialTheme.typography.titleMedium)
                Text(if (settings.enabled) "Status: Ativas" else "Status: Inativas", color = SocOnSurfaceVariant, style = MaterialTheme.typography.bodySmall)
            }
        }
        Text("Alertas são problemas detectados na escala. Notificações são lembretes enviados pelo celular.", color = SocOnSurfaceVariant, style = MaterialTheme.typography.bodySmall)
        NotificationToggle("Plantão amanhã", settings.notifyTomorrowShift) { onSettingsChange(settings.copy(notifyTomorrowShift = it)) }
        NotificationToggle("Folga amanhã", settings.notifyTomorrowRest) { onSettingsChange(settings.copy(notifyTomorrowRest = it)) }
        NotificationToggle("Saída do turno", settings.notifyShiftEnd) { onSettingsChange(settings.copy(notifyShiftEnd = it)) }

        HorizontalDivider(color = SocOnSurfaceVariant.copy(alpha = 0.16f))

        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Entrada do turno", color = SocOnSurface, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                Text("Receba um aviso antes do seu turno começar.", color = SocOnSurfaceVariant, style = MaterialTheme.typography.bodySmall)
            }
            Switch(checked = settings.notifyShiftStart, onCheckedChange = { onSettingsChange(settings.copy(notifyShiftStart = it)) })
        }
        shiftStartOptions.chunked(3).forEach { rowItems ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                rowItems.forEach { (minutes, label) ->
                    CollaboratorChip(
                        text = label,
                        selected = settings.minutesBeforeShift == minutes,
                        onClick = { onSettingsChange(settings.copy(minutesBeforeShift = minutes)) },
                        modifier = Modifier.weight(1f)
                    )
                }
                repeat(3 - rowItems.size) { Spacer(Modifier.weight(1f)) }
            }
        }
        val noticeTime = getShiftNotificationTime(referenceStart, settings.minutesBeforeShift)
        Text(
            text = if (isToday) {
                "Hoje: $referenceLabel começa às ${referenceStart.format(TimeFormatter)}. Aviso às ${noticeTime.format(TimeFormatter)}."
            } else {
                "Se o turno começa às ${referenceStart.format(TimeFormatter)}, você será avisado às ${noticeTime.format(TimeFormatter)}."
            },
            color = SocTertiary,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold
        )

        Text("Analista: ${selectedCollaborator.orEmpty().ifBlank { "nenhum selecionado" }}", color = SocOnSurfaceVariant, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
        TextButton(onClick = onReschedule) {
            Text("Reprogramar notificações", color = SocPrimary)
        }
    }
}

@Composable
private fun PauseSettingsCard(
    settings: NotificationSettings,
    selectedCollaborator: String?,
    referenceShift: ShiftDay?,
    isToday: Boolean,
    onSettingsChange: (NotificationSettings) -> Unit
) {
    val context = LocalContext.current
    val activity = context.findActivity()
    val pause = settings.pauseReminder
    val activeType = referenceShift?.type?.takeIf { it in PauseWindowShiftTypes } ?: ShiftType.MANHA
    val window = getPauseWindow(activeType)
    val currentPauseTime = offsetMinutesToPauseTime(activeType, pause.offsetMinutesAfterShiftStart)

    // Escolher um horário fora da janela permitida é aceito (a pessoa pode ter um
    // motivo real para isso) — só avisa, nunca bloqueia o salvamento.
    fun applyPauseTime(time: LocalTime) {
        val offset = pauseTimeToOffsetMinutes(activeType, time) ?: return
        onSettingsChange(settings.copy(pauseReminder = pause.copy(offsetMinutesAfterShiftStart = offset)))
    }

    SocCard(borderColor = SocTertiary.copy(alpha = 0.30f), containerColor = SocSurfaceElevated.copy(alpha = 0.86f)) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Pausa de 15 minutos", color = SocOnSurface, style = MaterialTheme.typography.titleMedium)
                Text("Horário calculado a partir do turno ${activeType.label.lowercase()} do analista selecionado.", color = SocOnSurfaceVariant, style = MaterialTheme.typography.bodySmall)
            }
            Switch(checked = pause.enabled, onCheckedChange = { onSettingsChange(settings.copy(pauseReminder = pause.copy(enabled = it))) })
        }

        if (window != null) {
            Text(
                "Permitido entre ${window.start.format(TimeFormatter)} e ${window.end.format(TimeFormatter)}",
                color = SocOnSurfaceVariant,
                style = MaterialTheme.typography.bodySmall
            )

            suggestedPauseTimes(activeType).chunked(3).forEach { rowItems ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    rowItems.forEach { time ->
                        CollaboratorChip(
                            text = time.format(TimeFormatter),
                            selected = currentPauseTime == time,
                            onClick = { applyPauseTime(time) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    repeat(3 - rowItems.size) { Spacer(Modifier.weight(1f)) }
                }
            }

            TextButton(onClick = {
                val hostActivity = activity ?: return@TextButton
                val initial = currentPauseTime ?: window.start
                TimePickerDialog(
                    hostActivity,
                    { _, hour, minute -> applyPauseTime(LocalTime.of(hour, minute)) },
                    initial.hour,
                    initial.minute,
                    true
                ).show()
            }) {
                Text("Outro horário", color = SocPrimary)
            }

            PauseSavedTimeCard(
                pauseTime = currentPauseTime,
                allowed = currentPauseTime?.let { isPauseTimeAllowed(activeType, it) } ?: true,
                window = window,
                shiftLabel = activeType.label
            )
        }

        Text("Analista: ${selectedCollaborator.orEmpty().ifBlank { "perfil selecionado" }}", color = SocOnSurfaceVariant, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/**
 * Marca o horário de pausa salvo (mesmo fora da lista de sugestões, ex.:
 * escolhido via "Outro horário") e avisa — sem bloquear — quando ele cai
 * fora da janela permitida daquele turno. A janela em si nunca muda; só a
 * escolha deixou de ser obrigatoriamente restrita a ela.
 */
@Composable
private fun PauseSavedTimeCard(pauseTime: LocalTime?, allowed: Boolean, window: PauseWindow, shiftLabel: String) {
    if (pauseTime == null) return
    val accent = if (allowed) SocTertiary else AlertWarning

    Surface(
        shape = PremiumShapes.cardSmall,
        color = accent.copy(alpha = 0.10f),
        border = androidx.compose.foundation.BorderStroke(1.dp, accent.copy(alpha = 0.40f))
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(
                    imageVector = if (allowed) Icons.Default.CheckCircle else Icons.Default.WarningAmber,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(18.dp)
                )
                Text("Horário salvo: ${pauseTime.format(TimeFormatter)}", color = SocOnSurface, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
            }
            Text(
                text = if (allowed) {
                    "Dentro da janela permitida da $shiftLabel."
                } else {
                    "Fora da janela permitida da $shiftLabel (${window.start.format(TimeFormatter)}–${window.end.format(TimeFormatter)}). A pausa foi salva mesmo assim."
                },
                color = if (allowed) SocOnSurfaceVariant else AlertWarning,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = if (allowed) FontWeight.Normal else FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun NotificationSummaryCard(
    settings: NotificationSettings,
    referenceShift: ShiftDay?,
    isToday: Boolean
) {
    val referenceType = referenceShift?.type?.takeIf { it in PauseWindowShiftTypes } ?: ShiftType.MANHA
    val referenceStart = referenceShift?.startLocalTime() ?: LocalTime.of(7, 0)
    val window = getPauseWindow(referenceType)
    val pauseTime = offsetMinutesToPauseTime(referenceType, settings.pauseReminder.offsetMinutesAfterShiftStart)
    val noticeTime = getShiftNotificationTime(referenceStart, settings.minutesBeforeShift)

    SocCard(borderColor = SocPrimary.copy(alpha = 0.22f)) {
        Text("Resumo", color = SocOnSurface, style = MaterialTheme.typography.titleMedium)
        if (isToday && referenceShift != null) {
            Text(
                "Hoje: ${referenceShift.type.label} ${referenceShift.startTime.orEmpty()}–${referenceShift.endTime.orEmpty()}",
                color = SocOnSurfaceVariant,
                style = MaterialTheme.typography.bodySmall
            )
            Text("Aviso de entrada: ${noticeTime.format(TimeFormatter)}", color = SocOnSurfaceVariant, style = MaterialTheme.typography.bodySmall)
        } else {
            Text("Entrada do turno: ${minutesBeforeShiftLabel(settings.minutesBeforeShift)}", color = SocOnSurfaceVariant, style = MaterialTheme.typography.bodySmall)
        }
        val pauseAllowed = pauseTime == null || isPauseTimeAllowed(referenceType, pauseTime)
        Text(
            text = "Pausa: ${pauseTime?.format(TimeFormatter) ?: "não configurada"}" + if (!pauseAllowed) " (fora da janela)" else "",
            color = if (pauseAllowed) SocOnSurfaceVariant else AlertWarning,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = if (pauseAllowed) FontWeight.Normal else FontWeight.SemiBold
        )
        if (window != null) {
            Text(
                "Janela permitida da ${referenceType.label}: ${window.start.format(TimeFormatter)}–${window.end.format(TimeFormatter)}",
                color = SocOnSurfaceVariant,
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

@Composable
private fun LocalStorageCard(result: br.com.leorvergani.escalasoc.data.parser.ScaleParseResult, onClear: () -> Unit) {
    SocCard(borderColor = SocPrimary.copy(alpha = 0.25f)) {
        Text("Armazenamento local", color = SocOnSurface, style = MaterialTheme.typography.titleMedium)
        Text("Arquivo salvo: ${ScaleSession.originalFileName ?: result.fileName}", color = SocOnSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text("Tamanho: ${formatBytes(ScaleSession.fileSizeBytes ?: 0L)}", color = SocOnSurfaceVariant)
        Text("Importado em: ${formatTimestamp(ScaleSession.lastImportTimestamp)}", color = SocOnSurfaceVariant)
        Text("Status: Escala salva no dispositivo", color = SocTertiary, style = MaterialTheme.typography.labelMedium)
        TextButton(onClick = onClear) {
            Text("Remover escala local", color = SocPrimary)
        }
    }
}

@Composable
private fun NotificationToggle(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = SocOnSurface, style = MaterialTheme.typography.bodyMedium)
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun ProfileMetricsRow(worked: Int, rest: Int, hours: Int) {
    val metrics = listOf(
        "Trabalho" to "${worked}d",
        "Folgas" to "${rest}d",
        "Horas" to "${hours}h"
    )
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        if (maxWidth < 330.dp) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(metrics) { (label, value) ->
                    ProfileMetric(label, value, Modifier.width(104.dp))
                }
            }
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                metrics.forEach { (label, value) ->
                    ProfileMetric(label, value, Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun ProfileMetric(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(PremiumShapes.cardSmall)
            .background(SocSurfaceElevated.copy(alpha = 0.62f))
            .border(1.dp, SocPrimary.copy(alpha = 0.18f), PremiumShapes.cardSmall)
            .padding(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(value, color = SocOnSurface, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Text(label, color = SocOnSurfaceVariant, style = MaterialTheme.typography.labelSmall)
    }
}

private val TimeFormatter = DateTimeFormatter.ofPattern("HH:mm")

private fun String?.initials(): String {
    val clean = this?.trim().orEmpty()
    return if (clean.isBlank()) "AS" else clean.take(2).uppercase()
}

private fun formatBytes(bytes: Long): String {
    val megabytes = bytes / (1024.0 * 1024.0)
    return "%.2f MB".format(megabytes)
}

private fun formatTimestamp(timestamp: Long?): String {
    if (timestamp == null || timestamp <= 0L) return "Não informado"
    val formatter = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")
    return Instant.ofEpochMilli(timestamp).atZone(ZoneId.systemDefault()).format(formatter)
}
