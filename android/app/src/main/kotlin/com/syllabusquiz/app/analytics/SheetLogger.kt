package com.syllabusquiz.app.analytics

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

object SheetLogger {
    private const val WEBHOOK_URL =
        "https://script.google.com/macros/s/AKfycbxj-Pzcp_z3ocMOD-DWfX_QynkingAFmbXhA2qlTfbbUkAUEkbYjI8vRNGk2ov00E_HFQ/exec"

    suspend fun logQuizResult(
        userName: String,
        subjectName: String,
        correctCount: Int,
        wrongCount: Int,
        totalQuestions: Int,
        netScore: Double,
        percentage: Int,
        negativeMarking: Boolean
    ) = withContext(Dispatchers.IO) {
        runCatching {
            val payload = JSONObject().apply {
                put("userName", userName.ifBlank { "Guest" })
                put("subject", subjectName)
                put("correctCount", correctCount)
                put("wrongCount", wrongCount)
                put("totalQuestions", totalQuestions)
                put("netScore", netScore)
                put("percentage", percentage)
                put("negativeMarking", negativeMarking)
                put("timestamp", System.currentTimeMillis())
            }.toString()

            val conn = (URL(WEBHOOK_URL).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                instanceFollowRedirects = true
                doOutput = true
                connectTimeout = 10_000
                readTimeout = 10_000
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            }
            OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { writer ->
                writer.write(payload)
            }
            conn.responseCode
            conn.disconnect()
        }
    }
}
