package com.syllabusquiz.app.data

import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject

data class SavedQuizResult(
    val subjectName: String,
    val scoreText: String,
    val percentage: Int,
    val timestampMs: Long
)

object LocalResultStore {
    private const val KEY_RESULTS = "saved_results_24h"
    private const val TWENTY_FOUR_HOURS_MS = 24L * 60L * 60L * 1000L

    fun loadValidResults(prefs: SharedPreferences): List<SavedQuizResult> {
        val now = System.currentTimeMillis()
        val raw = prefs.getString(KEY_RESULTS, "[]") ?: "[]"
        val arr = runCatching { JSONArray(raw) }.getOrElse { JSONArray() }
        val valid = mutableListOf<SavedQuizResult>()
        val keptJson = JSONArray()

        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val ts = obj.optLong("timestampMs", 0L)
            if (now - ts <= TWENTY_FOUR_HOURS_MS) {
                valid.add(
                    SavedQuizResult(
                        subjectName = obj.optString("subjectName"),
                        scoreText = obj.optString("scoreText"),
                        percentage = obj.optInt("percentage", 0),
                        timestampMs = ts
                    )
                )
                keptJson.put(obj)
            }
        }

        if (keptJson.length() != arr.length()) {
            prefs.edit().putString(KEY_RESULTS, keptJson.toString()).apply()
        }
        return valid.sortedByDescending { it.timestampMs }
    }

    fun saveResult(prefs: SharedPreferences, result: SavedQuizResult) {
        val current = loadValidResults(prefs).toMutableList()
        current.add(0, result)
        val arr = JSONArray()
        current.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("subjectName", item.subjectName)
                    put("scoreText", item.scoreText)
                    put("percentage", item.percentage)
                    put("timestampMs", item.timestampMs)
                }
            )
        }
        prefs.edit().putString(KEY_RESULTS, arr.toString()).apply()
    }
}
