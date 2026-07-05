package br.com.leorvergani.escalasoc.data.storage

import android.content.Context
import br.com.leorvergani.escalasoc.domain.model.PlantaoData
import br.com.leorvergani.escalasoc.domain.model.PlantaoShift
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDateTime

/**
 * Persistência do Plantão COSI, isolada de [ScaleLocalStorage]/[ScalePreferences].
 * Não compartilha preferências nem chaves com a escala normal (ScaleSession).
 */
class PlantaoLocalStorage(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PreferencesName, Context.MODE_PRIVATE)

    fun load(): PlantaoData? {
        val raw = prefs.getString(KeyData, null) ?: return null
        return runCatching {
            val json = JSONObject(raw)
            val shiftsJson = json.getJSONArray(KeyShifts)
            val shifts = (0 until shiftsJson.length()).map { index ->
                val shiftJson = shiftsJson.getJSONObject(index)
                PlantaoShift(
                    id = shiftJson.getString("id"),
                    plantonista = shiftJson.getString("plantonista"),
                    startDateTime = LocalDateTime.parse(shiftJson.getString("startDateTime")),
                    endDateTime = LocalDateTime.parse(shiftJson.getString("endDateTime")),
                    durationHours = shiftJson.getDouble("durationHours"),
                    source = if (shiftJson.has("source") && !shiftJson.isNull("source")) shiftJson.getString("source") else null
                )
            }
            PlantaoData(
                shifts = shifts,
                startDateTime = LocalDateTime.parse(json.getString("startDateTime")),
                endDateTime = LocalDateTime.parse(json.getString("endDateTime")),
                importDateTime = LocalDateTime.parse(json.getString("importDateTime")),
                source = json.getString("source"),
                warnings = json.optJSONArray("warnings").toStringList()
            )
        }.getOrNull()
    }

    fun save(data: PlantaoData) {
        val shiftsJson = JSONArray()
        data.shifts.forEach { shift ->
            shiftsJson.put(
                JSONObject()
                    .put("id", shift.id)
                    .put("plantonista", shift.plantonista)
                    .put("startDateTime", shift.startDateTime.toString())
                    .put("endDateTime", shift.endDateTime.toString())
                    .put("durationHours", shift.durationHours)
                    .put("source", shift.source)
            )
        }

        val warningsJson = JSONArray()
        data.warnings.forEach { warningsJson.put(it) }

        val json = JSONObject()
            .put(KeyShifts, shiftsJson)
            .put("startDateTime", data.startDateTime.toString())
            .put("endDateTime", data.endDateTime.toString())
            .put("importDateTime", data.importDateTime.toString())
            .put("source", data.source)
            .put("warnings", warningsJson)

        prefs.edit().putString(KeyData, json.toString()).apply()
    }

    fun clear() {
        prefs.edit().clear().apply()
    }

    private fun JSONArray?.toStringList(): List<String> {
        if (this == null) return emptyList()
        return (0 until length()).map { getString(it) }
    }

    private companion object {
        const val PreferencesName = "plantao_preferences"
        const val KeyData = "plantao_data"
        const val KeyShifts = "shifts"
    }
}
