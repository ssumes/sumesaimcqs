package com.syllabusquiz.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.syllabusquiz.app.analytics.SheetLogger
import com.syllabusquiz.app.data.QuizAttempt
import com.syllabusquiz.app.data.Subject
import com.syllabusquiz.app.ui.components.GlassCard
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

private data class SubjectGroup(
    val groupName: String,
    val quizzes: List<Subject>
)

private fun groupSubjectsByCourse(subjects: List<Subject>): List<SubjectGroup> {
    val grouped = linkedMapOf<String, MutableList<Subject>>()
    for (subject in subjects) {
        val separatorIndex = subject.name.indexOf(" - ")
        val groupKey = if (separatorIndex > 0) {
            subject.name.substring(0, separatorIndex).trim()
        } else {
            subject.name.trim()
        }
        grouped.getOrPut(groupKey) { mutableListOf() }.add(subject)
    }
    return grouped.entries.map { (key, list) ->
        SubjectGroup(groupName = key, quizzes = list)
    }
}

private fun displayQuizTitle(subject: Subject, groupName: String): String {
    val prefix = "$groupName - "
    return if (subject.name.startsWith(prefix)) {
        subject.name.removePrefix(prefix).trim()
    } else {
        subject.name
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubjectsScreen(
    db: FirebaseFirestore,
    uid: String,
    userEmail: String,
    userName: String = "",
    lastResultDetails: String = "",
    showAttemptsTab: Boolean = true,
    announcementText: String = "",
    announcementPublishedAtMs: Long = 0L,
    onStartQuiz: (Subject) -> Unit,
    onSignOut: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var subjects by remember { mutableStateOf<List<Subject>>(emptyList()) }
    var attempts by remember { mutableStateOf<List<QuizAttempt>>(emptyList()) }
    val expandedGroups = remember { mutableStateMapOf<String, Boolean>() }
    var isLoading by remember { mutableStateOf(true) }
    var isRefreshing by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var suggestionInput by remember { mutableStateOf("") }
    var isSendingSuggestion by remember { mutableStateOf(false) }
    var suggestionStatus by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    fun refreshData(silent: Boolean = false, fromPull: Boolean = false) {
        scope.launch {
            if (fromPull) {
                isRefreshing = true
                error = null
            } else if (!silent) {
                isLoading = true
                error = null
            }
            try {
                val subjectSnap = db.collection("subjects")
                    .orderBy("name", Query.Direction.ASCENDING)
                    .get()
                    .await()
                subjects = subjectSnap.documents.map { doc ->
                    Subject(
                        id = doc.id,
                        name = doc.getString("name").orEmpty(),
                        description = doc.getString("description").orEmpty(),
                        syllabusSummary = doc.getString("syllabusSummary").orEmpty(),
                        difficulty = doc.getString("difficulty") ?: "medium",
                        questionCount = (doc.getLong("questionCount") ?: 60L).toInt()
                    )
                }

                if (uid.isNotBlank()) {
                    val attemptSnap = db.collection("users")
                        .document(uid)
                        .collection("attempts")
                        .orderBy("startedAt", Query.Direction.DESCENDING)
                        .limit(50)
                        .get()
                        .await()
                    attempts = attemptSnap.documents.map { doc ->
                        QuizAttempt(
                            id = doc.id,
                            subjectId = doc.getString("subjectId").orEmpty(),
                            subjectName = doc.getString("subjectName").orEmpty(),
                            score = (doc.getLong("score") ?: 0L).toInt(),
                            totalQuestions = (doc.getLong("totalQuestions") ?: 60L).toInt(),
                            completed = doc.getBoolean("completed") ?: false
                        )
                    }
                }
            } catch (e: Exception) {
                if (!silent) {
                    error = e.localizedMessage ?: "Failed to load quizzes"
                }
            } finally {
                if (fromPull) {
                    isRefreshing = false
                } else if (!silent) {
                    isLoading = false
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        refreshData(silent = false)
        while (true) {
            delay(40_000L)
            refreshData(silent = true)
        }
    }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                    titleContentColor = Color.White,
                    actionIconContentColor = Color.White
                ),
                title = {
                    Column {
                        Text("sumesaimcqs", fontWeight = FontWeight.ExtraBold)
                        Text(
                            text = when {
                                userName.isNotBlank() -> "Hi, $userName!"
                                userEmail.isNotBlank() -> userEmail
                                else -> "Welcome!"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.72f)
                        )
                    }
                },
                actions = {
                    if (uid.isNotBlank()) {
                        IconButton(onClick = onSignOut) {
                            Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = "Sign Out")
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            val fiveHoursMs = 5L * 60L * 60L * 1000L
            val isAnnouncementActive = announcementText.isNotBlank() &&
                announcementPublishedAtMs > 0L &&
                (System.currentTimeMillis() - announcementPublishedAtMs) in 0L..fiveHoursMs

            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                cornerRadius = 16.dp,
                borderColor = if (isAnnouncementActive) {
                    MaterialTheme.colorScheme.secondary.copy(alpha = 0.55f)
                } else {
                    Color.White.copy(alpha = 0.14f)
                },
                containerColor = if (isAnnouncementActive) {
                    MaterialTheme.colorScheme.secondary.copy(alpha = 0.12f)
                } else {
                    Color.White.copy(alpha = 0.06f)
                },
                contentPadding = 12.dp
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Campaign,
                        contentDescription = "Announcement",
                        tint = if (isAnnouncementActive) {
                            MaterialTheme.colorScheme.secondary
                        } else {
                            Color.White.copy(alpha = 0.55f)
                        }
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "ANNOUNCEMENT",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (isAnnouncementActive) {
                                MaterialTheme.colorScheme.secondary
                            } else {
                                Color.White.copy(alpha = 0.55f)
                            }
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = if (isAnnouncementActive) {
                                announcementText
                            } else {
                                "No announcement is published by the admin yet."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isAnnouncementActive) {
                                Color.White
                            } else {
                                Color.White.copy(alpha = 0.65f)
                            }
                        )
                    }
                }
            }

            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                cornerRadius = 16.dp,
                contentPadding = 10.dp
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = suggestionInput,
                        onValueChange = {
                            suggestionInput = it
                            suggestionStatus = null
                        },
                        placeholder = {
                            Text(
                                "Send a suggestion to admin...",
                                style = MaterialTheme.typography.bodySmall
                            )
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = Color.White.copy(alpha = 0.18f),
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedPlaceholderColor = Color.White.copy(alpha = 0.5f),
                            unfocusedPlaceholderColor = Color.White.copy(alpha = 0.5f)
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = {
                            val text = suggestionInput.trim()
                            if (text.isNotEmpty() && !isSendingSuggestion) {
                                scope.launch {
                                    isSendingSuggestion = true
                                    val res = SheetLogger.sendSuggestion(
                                        userName = userName,
                                        suggestion = text,
                                        resultDetails = lastResultDetails
                                    )
                                    isSendingSuggestion = false
                                    if (res.isSuccess) {
                                        suggestionInput = ""
                                        suggestionStatus = "Thanks! Suggestion sent."
                                    } else {
                                        suggestionStatus = "Failed to send. Try again."
                                    }
                                }
                            }
                        },
                        enabled = suggestionInput.trim().isNotEmpty() && !isSendingSuggestion
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = "Send Suggestion",
                            tint = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
                if (suggestionStatus != null) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = suggestionStatus!!,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }

            if (showAttemptsTab && uid.isNotBlank()) {
                TabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = Color.White.copy(alpha = 0.04f),
                    contentColor = Color.White,
                    indicator = { tabPositions ->
                        TabRowDefaults.SecondaryIndicator(
                            modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                ) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        text = { Text("Subjects") }
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        text = { Text("My Attempts") },
                        icon = { Icon(Icons.Default.History, contentDescription = null) }
                    )
                }
            } else {
                selectedTab = 0
            }

            PullToRefreshBox(
                isRefreshing = isRefreshing,
                onRefresh = { refreshData(silent = false, fromPull = true) },
                modifier = Modifier.weight(1f)
            ) {
                when {
                    isLoading -> {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                        }
                    }
                    error != null -> {
                        Box(
                            Modifier
                                .fillMaxSize()
                                .padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            GlassCard {
                                Text(
                                    text = error!!,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                    selectedTab == 0 -> {
                        if (subjects.isEmpty()) {
                            Box(
                                Modifier
                                    .fillMaxSize()
                                    .padding(24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                GlassCard(modifier = Modifier.fillMaxWidth()) {
                                    Text(
                                        text = "No subjects published yet",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color.White
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = "Provide a syllabus to generate quizzes and they will appear here automatically.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = Color.White.copy(alpha = 0.7f)
                                    )
                                }
                            }
                        } else {
                            val groups = remember(subjects) { groupSubjectsByCourse(subjects) }
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(16.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                items(groups, key = { it.groupName }) { group ->
                                    val isExpanded = expandedGroups[group.groupName] ?: false
                                    SubjectDropdownCard(
                                        group = group,
                                        expanded = isExpanded,
                                        onToggleExpand = {
                                            expandedGroups[group.groupName] = !isExpanded
                                        },
                                        onStartQuiz = onStartQuiz
                                    )
                                }
                            }
                        }
                    }
                    else -> {
                        if (attempts.isEmpty()) {
                            Box(
                                Modifier
                                    .fillMaxSize()
                                    .padding(24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                GlassCard(modifier = Modifier.fillMaxWidth()) {
                                    Text(
                                        text = "No quiz attempts yet. Pick a subject to start!",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = Color.White.copy(alpha = 0.7f)
                                    )
                                }
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(attempts) { attempt ->
                                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                                        Text(
                                            text = attempt.subjectName,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = Color.White
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            text = if (attempt.completed) {
                                                "Score: ${attempt.score} / ${attempt.totalQuestions}"
                                            } else {
                                                "In Progress (${attempt.score} / ${attempt.totalQuestions})"
                                            },
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.secondary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SubjectDropdownCard(
    group: SubjectGroup,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onStartQuiz: (Subject) -> Unit
) {
    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onToggleExpand),
        cornerRadius = 22.dp,
        contentPadding = 16.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = group.groupName,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "${group.quizzes.size} ${if (group.quizzes.size == 1) "quiz" else "quizzes"} available • Tap to ${if (expanded) "collapse" else "view"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.65f)
                )
            }
            Icon(
                imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                contentDescription = if (expanded) "Collapse" else "Expand",
                tint = MaterialTheme.colorScheme.secondary
            )
        }

        AnimatedVisibility(visible = expanded) {
            Column(modifier = Modifier.padding(top = 12.dp)) {
                group.quizzes.forEachIndexed { idx, quiz ->
                    if (idx > 0) {
                        HorizontalDivider(
                            color = Color.White.copy(alpha = 0.1f),
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                    } else {
                        HorizontalDivider(
                            color = Color.White.copy(alpha = 0.12f),
                            modifier = Modifier.padding(bottom = 10.dp)
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onStartQuiz(quiz) }
                            .padding(vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = displayQuizTitle(quiz, group.groupName),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White
                            )
                            Spacer(Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                GlassBadge(text = "${quiz.questionCount} MCQs")
                                GlassBadge(text = quiz.difficulty.replaceFirstChar { it.uppercase() })
                            }
                        }
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = "Start Quiz",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GlassBadge(text: String) {
    Surface(
        shape = RoundedCornerShape(50),
        color = Color.White.copy(alpha = 0.1f)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.9f),
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}
