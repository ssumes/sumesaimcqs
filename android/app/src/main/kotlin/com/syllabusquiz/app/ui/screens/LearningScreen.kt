package com.syllabusquiz.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.remoteconfig.FirebaseRemoteConfig
import com.syllabusquiz.app.ui.components.GlassCard
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

private data class HiddenSyllabus(
    val id: String,
    val courseCode: String,
    val courseTitle: String,
    val year: Int,
    val syllabusText: String
)

@Composable
fun LearningScreen(
    userName: String = "",
    userYear: Int = 1,
    modifier: Modifier = Modifier
) {
    var hiddenSyllabi by remember { mutableStateOf<List<HiddenSyllabus>>(emptyList()) }
    var query by remember { mutableStateOf("") }
    var lockedSyllabus by remember { mutableStateOf<HiddenSyllabus?>(null) }
    var aiResponse by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        try {
            val snap = FirebaseFirestore.getInstance()
                .collection("learning_syllabi")
                .get()
                .await()
            hiddenSyllabi = snap.documents.map { doc ->
                HiddenSyllabus(
                    id = doc.id,
                    courseCode = doc.getString("courseCode").orEmpty(),
                    courseTitle = doc.getString("courseTitle").orEmpty(),
                    year = (doc.getLong("year") ?: 1L).toInt(),
                    syllabusText = doc.getString("syllabusText").orEmpty()
                )
            }
        } catch (_: Exception) {
        }
    }

    fun matchSyllabus(input: String): HiddenSyllabus? {
        val norm = input.lowercase()
        val compact = norm.replace(" ", "")
        // 1. Direct course code match
        hiddenSyllabi.firstOrNull { s ->
            val codeCompact = s.courseCode.lowercase().replace(" ", "")
            codeCompact.isNotBlank() && compact.contains(codeCompact)
        }?.let { return it }

        // 2. If already locked on a syllabus and user asks a follow-up without naming another course
        lockedSyllabus?.let { return it }

        // 3. Keyword overlap across syllabusText & courseTitle
        val tokens = norm.split(Regex("[^a-z0-9]+")).filter { it.length >= 3 }.toSet()
        if (tokens.isEmpty()) return null
        return hiddenSyllabi
            .map { s ->
                val hay = "${s.courseCode} ${s.courseTitle} ${s.syllabusText}".lowercase()
                val score = tokens.count { hay.contains(it) }
                s to score
            }
            .filter { it.second > 0 }
            .maxByOrNull { it.second }
            ?.first
    }

    fun askTutor() {
        val q = query.trim()
        if (q.isEmpty() || isLoading) return
        scope.launch {
            isLoading = true
            errorMsg = null
            try {
                if (hiddenSyllabi.isEmpty()) {
                    val snap = FirebaseFirestore.getInstance()
                        .collection("learning_syllabi")
                        .get()
                        .await()
                    hiddenSyllabi = snap.documents.map { doc ->
                        HiddenSyllabus(
                            id = doc.id,
                            courseCode = doc.getString("courseCode").orEmpty(),
                            courseTitle = doc.getString("courseTitle").orEmpty(),
                            year = (doc.getLong("year") ?: 1L).toInt(),
                            syllabusText = doc.getString("syllabusText").orEmpty()
                        )
                    }
                }

                val matched = matchSyllabus(q)
                try {
                    FirebaseFirestore.getInstance()
                        .collection("ai_search_logs")
                        .add(
                            mapOf(
                                "userName" to userName.ifBlank { "Guest" },
                                "userYear" to userYear,
                                "query" to q,
                                "matchedCourse" to (matched?.courseCode ?: "UNMATCHED"),
                                "timestampMs" to System.currentTimeMillis()
                            )
                        )
                } catch (_: Exception) {
                }
                if (matched == null) {
                    aiResponse = "I am locked to your course syllabi only. Please enter a valid course code or syllabus topic (e.g. MTH401 Dijkstra, INT335 SCAMPER, CHE110 Biodiversity)."
                    isLoading = false
                    return@launch
                }
                lockedSyllabus = matched

                val apiKey = FirebaseRemoteConfig.getInstance().getString("gemini_api_key").trim()
                if (apiKey.isBlank()) {
                    errorMsg = "AI Tutor is not configured by admin yet."
                    isLoading = false
                    return@launch
                }

                val answer = callLockedGeminiTutor(
                    apiKey = apiKey,
                    syllabus = matched,
                    userQuery = q
                )
                aiResponse = answer
            } catch (e: Exception) {
                errorMsg = e.localizedMessage ?: "Failed to get response."
            } finally {
                isLoading = false
            }
        }
    }

    Column(
        modifier = modifier
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 16.dp,
            borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f),
            contentPadding = 12.dp
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.School,
                        contentDescription = "AI Learning",
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = if (userName.isNotBlank()) {
                            "Welcome to SUMESAI for AI Assisted Learning, $userName"
                        } else {
                            "Welcome to SUMESAI for AI Assisted Learning"
                        },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = {
                            Text(
                                "Ask course code or topic (e.g. MTH401, Dijkstra)...",
                                style = MaterialTheme.typography.bodySmall
                            )
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { askTutor() }),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.secondary,
                            unfocusedBorderColor = Color.White.copy(alpha = 0.2f),
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedPlaceholderColor = Color.White.copy(alpha = 0.5f),
                            unfocusedPlaceholderColor = Color.White.copy(alpha = 0.5f)
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = { askTutor() },
                        enabled = query.isNotBlank() && !isLoading
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = "Teach Me",
                            tint = MaterialTheme.colorScheme.secondary
                        )
                    }
                }

                lockedSyllabus?.let { locked ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Lock,
                                contentDescription = "Locked",
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "Locked: ${locked.courseCode} - ${locked.courseTitle}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                lockedSyllabus = null
                                aiResponse = ""
                                query = ""
                            }
                        ) {
                            Text("Switch Topic", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }

        if (isLoading) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.secondary)
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Locking syllabus & preparing exam notes...",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.75f)
                )
            }
        } else if (errorMsg != null) {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                borderColor = MaterialTheme.colorScheme.error.copy(alpha = 0.5f)
            ) {
                Text(
                    text = errorMsg!!,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
        } else if (aiResponse.isNotBlank()) {
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                cornerRadius = 16.dp,
                contentPadding = 14.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                ) {
                    Text(
                        text = aiResponse,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White
                    )
                }
            }
        } else {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 16.dp,
                contentPadding = 14.dp
            ) {
                Text(
                    text = "Search any course code or topic from your studies.\n\nSUMESAI AI will lock onto that syllabus and explain it elaborately with:\n• Pin-point exam concepts\n• MCQ tips & tricks\n• Common exam traps to avoid",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.75f)
                )
            }
        }
    }
}

private suspend fun callLockedGeminiTutor(
    apiKey: String,
    syllabus: HiddenSyllabus,
    userQuery: String
): String = withContext(Dispatchers.IO) {
    val systemPrompt = """
        You are SUMESAI Study Tutor. You are STRICTLY LOCKED to the official syllabus below:
        Course: ${syllabus.courseCode} - ${syllabus.courseTitle}
        Syllabus:
        ${syllabus.syllabusText}

        STRICT RULES:
        1. You MUST ONLY answer study questions directly related to the syllabus above.
        2. If the student asks ANYTHING unrelated to this syllabus or unrelated to academic studies (such as casual chat, jokes, movies, personal advice, unrelated coding, politics, etc.), DO NOT answer it. Reply ONLY with:
           "I am locked to your course syllabi only. Please ask about a topic from ${syllabus.courseCode} or another course in your syllabus."
        3. For valid syllabus topics, structure your answer clearly as:
           📌 LOCKED TOPIC: [Course Code & matched Unit/Topic]
           📖 DETAILED EXPLANATION: [Elaborate, crystal-clear explanation with examples]
           🎯 PIN-POINT EXAM BULLETS: [Crisp, high-yield points to memorize]
           ⚠️ MCQ TIPS & TRAPS: [Specific MCQ tricks, edge cases, and common traps exam setters use]
    """.trimIndent()

    val payload = JSONObject().apply {
        put("systemInstruction", JSONObject().apply {
            put("parts", JSONArray().put(JSONObject().put("text", systemPrompt)))
        })
        put("contents", JSONArray().put(JSONObject().apply {
            put("role", "user")
            put("parts", JSONArray().put(JSONObject().put("text", userQuery)))
        }))
    }.toString()

    val models = listOf(
        "gemini-3.5-flash-lite",
        "gemini-3.1-flash-lite",
        "gemini-flash-lite-latest",
        "gemini-flash-latest",
        "gemini-3-flash-preview",
        "gemini-2.5-flash-lite"
    )
    var lastError = "AI service unavailable."
    for (model in models) {
        val url = URL("https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent?key=${URLEncoder.encode(apiKey, "UTF-8")}")
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            setRequestProperty("Content-Type", "application/json")
            connectTimeout = 20_000
            readTimeout = 60_000
            doOutput = true
        }
        conn.outputStream.use { it.write(payload.toByteArray(Charsets.UTF_8)) }
        val code = conn.responseCode
        if (code in 200..299) {
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            val json = JSONObject(body)
            return@withContext json
                .getJSONArray("candidates")
                .getJSONObject(0)
                .getJSONObject("content")
                .getJSONArray("parts")
                .getJSONObject(0)
                .getString("text")
        } else {
            val err = conn.errorStream?.bufferedReader()?.use { it.readText() } ?: "HTTP $code"
            lastError = "HTTP $code ($model): ${err.take(180)}"
            if (code !in listOf(404, 429, 500, 503)) break
        }
    }
    throw RuntimeException(lastError)
}
