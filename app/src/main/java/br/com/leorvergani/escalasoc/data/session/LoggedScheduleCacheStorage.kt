package br.com.leorvergani.escalasoc.data.session

import android.content.Context
import br.com.leorvergani.escalasoc.data.parser.ScaleParseResult
import br.com.leorvergani.escalasoc.data.schedule.AssignmentType
import br.com.leorvergani.escalasoc.data.schedule.LocationMode
import br.com.leorvergani.escalasoc.data.schedule.Member
import br.com.leorvergani.escalasoc.data.schedule.ScheduleAssignment
import br.com.leorvergani.escalasoc.data.team.TeamConfig
import br.com.leorvergani.escalasoc.domain.model.PlantaoData
import br.com.leorvergani.escalasoc.domain.model.PlantaoShift
import br.com.leorvergani.escalasoc.domain.model.ShiftDay
import br.com.leorvergani.escalasoc.domain.model.ShiftType
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import org.json.JSONArray
import org.json.JSONObject

/**
 * Versão do formato JSON persistido por [LoggedScheduleCacheStorage].
 * Incrementar sempre que um campo novo e obrigatório para a leitura correta
 * do cache for adicionado (FASE 7k-2 introduziu os metadados leves de sync;
 * FASE 7k-3a introduziu o histórico de dois períodos, `schedulePeriods`).
 * Um cache salvo numa versão anterior continua carregando normalmente — os
 * campos novos apenas voltam `null`/default (ver [LoggedScheduleCacheStorage.load]).
 */
const val LOGGED_SCHEDULE_CACHE_SCHEMA_VERSION = 3

class LoggedScheduleCacheStorage(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PreferencesName, Context.MODE_PRIVATE)

    fun load(userEmail: String?): LoggedScheduleState? {
        val normalizedEmail = userEmail.normalizedEmailOrNull() ?: return null
        val raw = prefs.getString(KeyData, null) ?: return null
        return runCatching {
            val json = JSONObject(raw)
            if (json.getString("userEmail") != normalizedEmail) return null
            val source = runCatching {
                ScheduleSource.valueOf(json.optString("source", ScheduleSource.FIREBASE.name))
            }.getOrDefault(ScheduleSource.FIREBASE)

            LoggedScheduleState(
                isLoading = false,
                source = source,
                member = json.optJSONObject("member")?.toMember(),
                team = json.optJSONObject("team")?.toTeamConfig(),
                teamId = json.stringOrNull("teamId"),
                scaleName = json.stringOrNull("scaleName"),
                scale = json.optJSONObject("scale")?.toScaleParseResult(),
                // FASE 7k-3a: cache salvo antes desta fase (schema < 3) não tem
                // "schedulePeriods" — cai para o único "scale" que já existia, como
                // histórico de um item só (compatibilidade, ver seção 2 da spec).
                schedulePeriods = json.optJSONArray("schedulePeriods")?.toScaleParseResults()
                    ?: listOfNotNull(json.optJSONObject("scale")?.toScaleParseResult()),
                scheduleAssignments = json.optJSONArray("scheduleAssignments").toScheduleAssignments(),
                plantao = json.optJSONObject("plantao")?.toPlantaoData(),
                lastSyncAt = json.stringOrNull("lastSyncAt")?.let(Instant::parse),
                plantaoMessage = json.stringOrNull("plantaoMessage"),
                // FASE 7k-2: campos novos — ausentes num cache salvo antes desta
                // fase (schema v1), então caem em null/1 sem quebrar a leitura.
                activeSchedulePeriodId = json.stringOrNull("activeSchedulePeriodId"),
                activeScheduleUpdatedAt = json.stringOrNull("activeScheduleUpdatedAt")?.let(Instant::parse),
                activeOnCallPeriodId = json.stringOrNull("activeOnCallPeriodId"),
                activeOnCallUpdatedAt = json.stringOrNull("activeOnCallUpdatedAt")?.let(Instant::parse),
                lastFullSyncAt = json.stringOrNull("lastFullSyncAt")?.let(Instant::parse),
                lastAttemptedSyncAt = json.stringOrNull("lastAttemptedSyncAt")?.let(Instant::parse),
                cachedAt = json.stringOrNull("cachedAt")?.let(Instant::parse),
                cacheSchemaVersion = if (json.has("cacheSchemaVersion")) json.optInt("cacheSchemaVersion", 1) else 1
            )
        }.getOrNull()
    }

    fun save(userEmail: String?, state: LoggedScheduleState) {
        val normalizedEmail = userEmail.normalizedEmailOrNull() ?: return
        val json = JSONObject()
            .put("userEmail", normalizedEmail)
            .put("source", state.source.name)
            .putNullable("member", state.member?.toJson())
            .putNullable("team", state.team?.toJson())
            .putNullable("teamId", state.teamId)
            .putNullable("scaleName", state.scaleName)
            .putNullable("scale", state.scale?.toJson())
            .put("schedulePeriods", state.schedulePeriods.toJsonScaleParseResultArray())
            .put("scheduleAssignments", state.scheduleAssignments.toJsonScheduleAssignmentArray())
            .putNullable("plantao", state.plantao?.toJson())
            .putNullable("lastSyncAt", state.lastSyncAt?.toString())
            .putNullable("plantaoMessage", state.plantaoMessage)
            // FASE 7k-2: metadados leves de sync. Nunca salvar token/senha aqui.
            .putNullable("activeSchedulePeriodId", state.activeSchedulePeriodId)
            .putNullable("activeScheduleUpdatedAt", state.activeScheduleUpdatedAt?.toString())
            .putNullable("activeOnCallPeriodId", state.activeOnCallPeriodId)
            .putNullable("activeOnCallUpdatedAt", state.activeOnCallUpdatedAt?.toString())
            .putNullable("lastFullSyncAt", state.lastFullSyncAt?.toString())
            .putNullable("lastAttemptedSyncAt", state.lastAttemptedSyncAt?.toString())
            .putNullable("cachedAt", state.cachedAt?.toString())
            .put("cacheSchemaVersion", LOGGED_SCHEDULE_CACHE_SCHEMA_VERSION)

        prefs.edit().putString(KeyData, json.toString()).apply()
    }

    fun clear() {
        prefs.edit().remove(KeyData).apply()
    }

    private fun Member.toJson(): JSONObject = JSONObject()
        .put("memberId", memberId)
        .put("teamId", teamId)
        .put("displayName", displayName)
        .put("scaleName", scaleName)
        .putNullable("email", email)
        .put("active", active)
        .put("roles", roles.toJsonStringArray())
        .putNullable("defaultWorkPatternId", defaultWorkPatternId)
        .put("createdAt", createdAt.toString())
        .put("updatedAt", updatedAt.toString())

    private fun JSONObject.toMember(): Member = Member(
        memberId = getString("memberId"),
        teamId = getString("teamId"),
        displayName = getString("displayName"),
        scaleName = getString("scaleName"),
        email = stringOrNull("email"),
        active = getBoolean("active"),
        roles = optJSONArray("roles").toStringList(),
        defaultWorkPatternId = stringOrNull("defaultWorkPatternId"),
        createdAt = Instant.parse(getString("createdAt")),
        updatedAt = Instant.parse(getString("updatedAt"))
    )

    private fun TeamConfig.toJson(): JSONObject = JSONObject()
        .put("teamId", teamId)
        .put("teamName", teamName)
        .put("plantaoLabel", plantaoLabel)
        .put("active", active)
        .put("approverEmails", approverEmails.toJsonStringArray())
        .put("adminEmails", adminEmails.toJsonStringArray())
        .put("createdAt", createdAt.toString())
        .put("updatedAt", updatedAt.toString())

    private fun JSONObject.toTeamConfig(): TeamConfig = TeamConfig(
        teamId = getString("teamId"),
        teamName = getString("teamName"),
        plantaoLabel = getString("plantaoLabel"),
        active = getBoolean("active"),
        approverEmails = optJSONArray("approverEmails").toStringList(),
        adminEmails = optJSONArray("adminEmails").toStringList(),
        createdAt = Instant.parse(getString("createdAt")),
        updatedAt = Instant.parse(getString("updatedAt"))
    )

    private fun ScaleParseResult.toJson(): JSONObject = JSONObject()
        .put("fileName", fileName)
        .putNullable("periodStart", periodStart?.toString())
        .putNullable("periodEnd", periodEnd?.toString())
        .put("sheetNames", sheetNames.toJsonStringArray())
        .put("collaborators", collaborators.toJsonStringArray())
        .putNullable("selectedCollaborator", selectedCollaborator)
        .put("days", days.toJsonShiftDayArray())
        .put("warnings", warnings.toJsonStringArray())
        .put("errors", errors.toJsonStringArray())
        .put("hasEscalaSheet", hasEscalaSheet)
        .put("hasEscalistasSheet", hasEscalistasSheet)

    private fun JSONObject.toScaleParseResult(): ScaleParseResult = ScaleParseResult(
        fileName = getString("fileName"),
        periodStart = stringOrNull("periodStart")?.let(LocalDate::parse),
        periodEnd = stringOrNull("periodEnd")?.let(LocalDate::parse),
        sheetNames = optJSONArray("sheetNames").toStringList(),
        collaborators = optJSONArray("collaborators").toStringList(),
        selectedCollaborator = stringOrNull("selectedCollaborator"),
        days = optJSONArray("days").toShiftDays(),
        warnings = optJSONArray("warnings").toStringList(),
        errors = optJSONArray("errors").toStringList(),
        hasEscalaSheet = optBoolean("hasEscalaSheet", false),
        hasEscalistasSheet = optBoolean("hasEscalistasSheet", false)
    )

    private fun ShiftDay.toJson(): JSONObject = JSONObject()
        .put("date", date.toString())
        .put("dayOfWeek", dayOfWeek)
        .put("type", type.name)
        .put("status", status)
        .put("label", label)
        .putNullable("startTime", startTime)
        .putNullable("endTime", endTime)
        .put("crossesMidnight", crossesMidnight)
        .putNullable("sourceStatus", sourceStatus)
        .putNullable("notes", notes)
        .put("teamMembers", teamMembers.toJsonStringArray())
        .put("isRealData", isRealData)

    private fun JSONObject.toShiftDay(): ShiftDay = ShiftDay(
        date = LocalDate.parse(getString("date")),
        dayOfWeek = optString("dayOfWeek"),
        type = ShiftType.valueOf(getString("type")),
        status = optString("status"),
        label = optString("label"),
        startTime = stringOrNull("startTime"),
        endTime = stringOrNull("endTime"),
        crossesMidnight = optBoolean("crossesMidnight", false),
        sourceStatus = stringOrNull("sourceStatus"),
        notes = stringOrNull("notes"),
        teamMembers = optJSONArray("teamMembers").toStringList(),
        isRealData = optBoolean("isRealData", false)
    )

    private fun ScheduleAssignment.toJson(): JSONObject = JSONObject()
        .put("assignmentId", assignmentId)
        .put("teamId", teamId)
        .put("periodId", periodId)
        .putNullable("memberId", memberId)
        .putNullable("memberEmail", memberEmail)
        .put("scaleName", scaleName)
        .put("date", date.toString())
        .put("assignmentType", assignmentType.name)
        .putNullable("shiftId", shiftId)
        .putNullable("shiftName", shiftName)
        .putNullable("startDateTime", startDateTime?.toString())
        .putNullable("endDateTime", endDateTime?.toString())
        .putNullable("breakStartDateTime", breakStartDateTime?.toString())
        .putNullable("breakEndDateTime", breakEndDateTime?.toString())
        .put("locationMode", locationMode.name)
        .putNullable("dailyHours", dailyHours)
        .putNullable("reason", reason)
        .putNullable("note", note)
        .putNullable("sourceFileId", sourceFileId)
        .put("createdAt", createdAt.toString())
        .put("updatedAt", updatedAt.toString())

    private fun JSONObject.toScheduleAssignment(): ScheduleAssignment = ScheduleAssignment(
        assignmentId = getString("assignmentId"),
        teamId = getString("teamId"),
        periodId = getString("periodId"),
        memberId = stringOrNull("memberId"),
        memberEmail = stringOrNull("memberEmail"),
        scaleName = getString("scaleName"),
        date = LocalDate.parse(getString("date")),
        assignmentType = AssignmentType.valueOf(getString("assignmentType")),
        shiftId = stringOrNull("shiftId"),
        shiftName = stringOrNull("shiftName"),
        startDateTime = stringOrNull("startDateTime")?.let(LocalDateTime::parse),
        endDateTime = stringOrNull("endDateTime")?.let(LocalDateTime::parse),
        breakStartDateTime = stringOrNull("breakStartDateTime")?.let(LocalDateTime::parse),
        breakEndDateTime = stringOrNull("breakEndDateTime")?.let(LocalDateTime::parse),
        locationMode = LocationMode.valueOf(optString("locationMode", LocationMode.NOT_APPLICABLE.name)),
        dailyHours = if (has("dailyHours") && !isNull("dailyHours")) getDouble("dailyHours") else null,
        reason = stringOrNull("reason"),
        note = stringOrNull("note"),
        sourceFileId = stringOrNull("sourceFileId"),
        createdAt = Instant.parse(getString("createdAt")),
        updatedAt = Instant.parse(getString("updatedAt"))
    )

    private fun PlantaoData.toJson(): JSONObject = JSONObject()
        .put("shifts", shifts.toJsonPlantaoShiftArray())
        .put("startDateTime", startDateTime.toString())
        .put("endDateTime", endDateTime.toString())
        .put("importDateTime", importDateTime.toString())
        .put("source", source)
        .put("warnings", warnings.toJsonStringArray())

    private fun JSONObject.toPlantaoData(): PlantaoData = PlantaoData(
        shifts = optJSONArray("shifts").toPlantaoShifts(),
        startDateTime = LocalDateTime.parse(getString("startDateTime")),
        endDateTime = LocalDateTime.parse(getString("endDateTime")),
        importDateTime = LocalDateTime.parse(getString("importDateTime")),
        source = getString("source"),
        warnings = optJSONArray("warnings").toStringList()
    )

    private fun PlantaoShift.toJson(): JSONObject = JSONObject()
        .put("id", id)
        .put("plantonista", plantonista)
        .put("startDateTime", startDateTime.toString())
        .put("endDateTime", endDateTime.toString())
        .put("durationHours", durationHours)
        .putNullable("source", source)

    private fun JSONObject.toPlantaoShift(): PlantaoShift = PlantaoShift(
        id = getString("id"),
        plantonista = getString("plantonista"),
        startDateTime = LocalDateTime.parse(getString("startDateTime")),
        endDateTime = LocalDateTime.parse(getString("endDateTime")),
        durationHours = getDouble("durationHours"),
        source = stringOrNull("source")
    )

    private fun List<String>.toJsonStringArray(): JSONArray = JSONArray().also { array ->
        forEach { array.put(it) }
    }

    private fun List<ShiftDay>.toJsonShiftDayArray(): JSONArray = JSONArray().also { array ->
        forEach { array.put(it.toJson()) }
    }

    private fun List<ScheduleAssignment>.toJsonScheduleAssignmentArray(): JSONArray = JSONArray().also { array ->
        forEach { array.put(it.toJson()) }
    }

    private fun List<ScaleParseResult>.toJsonScaleParseResultArray(): JSONArray = JSONArray().also { array ->
        forEach { array.put(it.toJson()) }
    }

    private fun JSONArray.toScaleParseResults(): List<ScaleParseResult> {
        return (0 until length()).map { getJSONObject(it).toScaleParseResult() }
    }

    private fun List<PlantaoShift>.toJsonPlantaoShiftArray(): JSONArray = JSONArray().also { array ->
        forEach { array.put(it.toJson()) }
    }

    private fun JSONArray?.toStringList(): List<String> {
        if (this == null) return emptyList()
        return (0 until length()).map { getString(it) }
    }

    private fun JSONArray?.toShiftDays(): List<ShiftDay> {
        if (this == null) return emptyList()
        return (0 until length()).map { getJSONObject(it).toShiftDay() }
    }

    private fun JSONArray?.toScheduleAssignments(): List<ScheduleAssignment> {
        if (this == null) return emptyList()
        return (0 until length()).map { getJSONObject(it).toScheduleAssignment() }
    }

    private fun JSONArray?.toPlantaoShifts(): List<PlantaoShift> {
        if (this == null) return emptyList()
        return (0 until length()).map { getJSONObject(it).toPlantaoShift() }
    }

    private fun JSONObject.putNullable(name: String, value: Any?): JSONObject {
        put(name, value ?: JSONObject.NULL)
        return this
    }

    private fun JSONObject.stringOrNull(name: String): String? {
        return if (has(name) && !isNull(name)) getString(name) else null
    }

    private fun String?.normalizedEmailOrNull(): String? = this?.trim()?.lowercase()?.takeIf { it.isNotBlank() }

    private companion object {
        const val PreferencesName = "logged_schedule_cache"
        const val KeyData = "latest_logged_schedule"
    }
}
