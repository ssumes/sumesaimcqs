package com.syllabusquiz.app.analytics

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object SheetLogger {
    private const val WEBHOOK_URL =
        "https://script.google.com/macros/s/AKfycbxj-Pzcp_z3ocMOD-DWfX_QynkingAFmbXhA2qlTfbbUkAUEkbYjI8vRNGk2ov00E_HFQ/exec"

    private fun fetchPublicIp(): String {
        return runCatching {
            val conn = (URL("https://api.ipify.org?format=text").openConnection() as HttpURLConnection).apply {
                connectTimeout = 4_000
                readTimeout = 4_000
            }
            conn.inputStream.bufferedReader().use { it.readText().trim() }.ifBlank { "unknown" }
        }.getOrDefault("unknown")
    }

    private fun postJson(payload: JSONObject) {
        val conn = (URL(WEBHOOK_URL).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            instanceFollowRedirects = true
            doOutput = true
            connectTimeout = 10_000
            readTimeout = 10_000
            setRequestProperty("Content-Type", "application/json; charset=UTF-8")
        }
        OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { writer ->
            writer.write(payload.toString())
        }
        conn.responseCode
        conn.disconnect()
    }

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
            val formattedTime = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())
            val ip = fetchPublicIp()
            val details = "$subjectName: $correctCount/$totalQuestions (net=$netScore, $percentage%, neg=$negativeMarking)"
            val payload = JSONObject().apply {
                put("type", "quiz_result")
                put("userName", userName.ifBlank { "Guest" })
                put("suggestion", "QUIZ ATTEMPT: $details")
                put("time", formattedTime)
                put("ipAddress", ip)
                put("resultDetails", details)
                put("subject", subjectName)
                put("correctCount", correctCount)
                put("wrongCount", wrongCount)
                put("totalQuestions", totalQuestions)
                put("netScore", netScore)
                put("percentage", percentage)
                put("negativeMarking", negativeMarking)
                put("timestamp", System.currentTimeMillis())
            }
            postJson(payload)
        }
    }

    suspend fun sendRequestedContent(
        userName: String,
        requestedText: String,
        resultDetails: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val formattedTime = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())
            val ip = fetchPublicIp()
            val payload = JSONObject().apply {
                put("type", "requested_content")
                put("userName", userName.ifBlank { "Guest" })
                put("suggestion", "REQUESTED CONTENT: $requestedText")
                put("time", formattedTime)
                put("ipAddress", ip)
                put("resultDetails", resultDetails.ifBlank { "No quiz attempted yet" })
                put("timestamp", System.currentTimeMillis())
            }
            postJson(payload)
        }
    }

    suspend fun sendSuggestion(
        userName: String,
        suggestion: String,
        resultDetails: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val formattedTime = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())
            val ip = fetchPublicIp()
            val payload = JSONObject().apply {
                put("type", "suggestion")
                put("userName", userName.ifBlank { "Guest" })
                put("suggestion", suggestion)
                put("time", formattedTime)
                put("ipAddress", ip)
                put("resultDetails", resultDetails.ifBlank { "No quiz attempted yet" })
                put("timestamp", System.currentTimeMillis())
            }
            postJson(payload)
        }
    }
}
