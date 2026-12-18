package com.syllabusquiz.app.ui.screens

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.graphics.BitmapFactory
import android.os.Build
import android.util.Base64
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.core.app.NotificationCompat
import com.syllabusquiz.app.MainActivity
import com.syllabusquiz.app.R
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Newspaper
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.Dialog
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.syllabusquiz.app.analytics.SheetLogger
import com.syllabusquiz.app.data.QuizAttempt
import com.syllabusquiz.app.data.ProblemQuestion
import com.syllabusquiz.app.data.SavedQuizResult
import com.syllabusquiz.app.data.Subject
import com.syllabusquiz.app.data.mth401ProblemQuestions
import com.syllabusquiz.app.ui.components.GlassCard
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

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
    prefs: SharedPreferences,
    uid: String,
    userEmail: String,
    userName: String = "",
    userYear: Int = 1,
    lastResultDetails: String = "",
    savedResults24h: List<SavedQuizResult> = emptyList(),
    showAttemptsTab: Boolean = true,
    announcementText: String = "",
    announcementPublishedAtMs: Long = 0L,
    onStartQuiz: (Subject) -> Unit,
    onSignOut: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var bottomTab by remember { mutableIntStateOf(0) } // 0 = Tests, 1 = Updates
    var activeYearTab by remember(userYear) { mutableIntStateOf(userYear.coerceIn(1, 4)) }
    var subjects by remember { mutableStateOf<List<Subject>>(emptyList()) }
    var attempts by remember { mutableStateOf<List<QuizAttempt>>(emptyList()) }
    var newsUpdates by remember { mutableStateOf<List<NewsUpdateItem>>(emptyList()) }
    var codingProblems by remember { mutableStateOf<List<CodingProblemItem>>(emptyList()) }
    var selectedCodingProblem by remember { mutableStateOf<CodingProblemItem?>(null) }
    val expandedGroups = remember { mutableStateMapOf<String, Boolean>() }

    DisposableEffect(Unit) {
        val db = FirebaseFirestore.getInstance()
        val newsReg = db.collection("news_updates")
            .orderBy("createdAtMs", Query.Direction.DESCENDING)
            .limit(30)
            .addSnapshotListener { snap, _ ->
                if (snap != null) {
                    newsUpdates = snap.documents.map { doc ->
                        NewsUpdateItem(
                            id = doc.id,
                            title = doc.getString("title").orEmpty(),
                            body = doc.getString("body").orEmpty(),
                            imageBase64 = doc.getString("imageBase64").orEmpty(),
                            layout = doc.getString("layout") ?: "photo_and_news",
                            align = doc.getString("align") ?: "left",
                            createdAtMs = doc.getLong("createdAtMs") ?: 0L
                        )
                    }
                }
            }
        val codeReg = db.collection("coding_problems")
            .orderBy("createdAtMs", Query.Direction.DESCENDING)
            .limit(50)
            .addSnapshotListener { snap, _ ->
                if (snap != null) {
                    codingProblems = snap.documents.map { doc ->
                        CodingProblemItem(
                            id = doc.id,
                            subjectCode = doc.getString("subjectCode").orEmpty(),
                            title = doc.getString("title").orEmpty(),
                            language = doc.getString("language") ?: "C++",
                            difficulty = doc.getString("difficulty") ?: "medium",
                            problemStatement = doc.getString("problemStatement").orEmpty(),
                            sampleInput = doc.getString("sampleInput").orEmpty(),
                            sampleOutput = doc.getString("sampleOutput").orEmpty(),
                            starterCode = doc.getString("starterCode").orEmpty(),
                            solutionCode = doc.getString("solutionCode").orEmpty()
                        )
                    }
                }
            }
        onDispose {
            newsReg.remove()
            codeReg.remove()
        }
    }
    var isLoading by remember { mutableStateOf(true) }
    var isRefreshing by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var suggestionInput by remember { mutableStateOf("") }
    var isSendingSuggestion by remember { mutableStateOf(false) }
    var suggestionStatus by remember { mutableStateOf<String?>(null) }
    var showRequestDialog by remember { mutableStateOf(false) }
    var requestInput by remember { mutableStateOf("") }
    var isSendingRequest by remember { mutableStateOf(false) }
    var requestStatus by remember { mutableStateOf<String?>(null) }
    var showSuggestionTip by remember {
        mutableStateOf(!prefs.getBoolean("seen_suggestion_tip", false))
    }

    LaunchedEffect(showSuggestionTip) {
        if (showSuggestionTip) {
            delay(4_000L)
            prefs.edit().putBoolean("seen_suggestion_tip", true).apply()
            showSuggestionTip = false
        }
    }

    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    fun sendNewQuizNotification(quizNames: List<String>) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channelId = "sumesai_new_quizzes"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            manager.createNotificationChannel(
                NotificationChannel(channelId, "New Quizzes", NotificationManager.IMPORTANCE_DEFAULT)
            )
        }
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingOpen = PendingIntent.getActivity(
            context,
            3001,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val subjectsList = quizNames.map { it.substringBefore(" - ").trim() }.distinct().joinToString(", ")
        val notif = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("New Quiz Released!")
            .setContentText("New quiz released in $subjectsList. Check it out and attempt it!")
            .setAutoCancel(true)
            .setContentIntent(pendingOpen)
            .build()
        manager.notify(3001, notif)
    }

    fun checkNewQuizzes(loaded: List<Subject>) {
        val yearSubjects = loaded.filter { it.year == activeYearTab }
        val knownRaw = prefs.getStringSet("known_subject_ids", null)
        val currentIds = yearSubjects.map { it.id }.toSet()
        if (knownRaw == null) {
            prefs.edit().putStringSet("known_subject_ids", currentIds).apply()
            return
        }
        val newlyAdded = yearSubjects.filter { it.id !in knownRaw }
        if (newlyAdded.isNotEmpty()) {
            prefs.edit().putStringSet("known_subject_ids", knownRaw + currentIds).apply()
            sendNewQuizNotification(newlyAdded.map { it.name })
        }
    }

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
                val loaded = subjectSnap.documents.map { doc ->
                    Subject(
                        id = doc.id,
                        name = doc.getString("name").orEmpty(),
                        description = doc.getString("description").orEmpty(),
                        syllabusSummary = doc.getString("syllabusSummary").orEmpty(),
                        difficulty = doc.getString("difficulty") ?: "medium",
                        questionCount = (doc.getLong("questionCount") ?: 60L).toInt(),
                        year = (doc.getLong("year") ?: 1L).toInt()
                    )
                }
                subjects = loaded
                checkNewQuizzes(loaded)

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
            delay(5_000L)
            refreshData(silent = true)
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(
                drawerContainerColor = Color(0xFF0E1528),
                drawerContentColor = Color.White,
                modifier = Modifier.width(300.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp)
                ) {
                    Text(
                        text = "Recent Results (24h)",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Saved locally for 24 hours, then auto-deleted.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.6f)
                    )
                    Spacer(Modifier.height(14.dp))
                    HorizontalDivider(color = Color.White.copy(alpha = 0.14f))
                    Spacer(Modifier.height(12.dp))

                    if (savedResults24h.isEmpty()) {
                        Text(
                            text = "No recent results in the last 24 hours.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.65f)
                        )
                    } else {
                        val timeFmt = remember { SimpleDateFormat("hh:mm a", Locale.US) }
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(savedResults24h) { item ->
                                GlassCard(
                                    modifier = Modifier.fillMaxWidth(),
                                    cornerRadius = 14.dp,
                                    contentPadding = 12.dp
                                ) {
                                    Text(
                                        text = item.subjectName,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color.White
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = "${item.scoreText} (${item.percentage}%) • ${timeFmt.format(Date(item.timestampMs))}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    ) {
        Scaffold(
            containerColor = Color.Transparent,
            bottomBar = {
                NavigationBar(
                    containerColor = Color(0xFF0E1528).copy(alpha = 0.94f),
                    contentColor = Color.White
                ) {
                    NavigationBarItem(
                        selected = bottomTab == 0,
                        onClick = { bottomTab = 0 },
                        icon = { Icon(Icons.Default.Quiz, contentDescription = "Tests") },
                        label = { Text("Tests") },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = Color(0xFF2DD4BF),
                            selectedTextColor = Color(0xFF2DD4BF),
                            unselectedIconColor = Color.White.copy(alpha = 0.6f),
                            unselectedTextColor = Color.White.copy(alpha = 0.6f),
                            indicatorColor = Color(0xFF2DD4BF).copy(alpha = 0.16f)
                        )
                    )
                    NavigationBarItem(
                        selected = bottomTab == 2,
                        onClick = { bottomTab = 2 },
                        icon = { Icon(Icons.Default.School, contentDescription = "Learning") },
                        label = { Text("Learning") },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = Color(0xFF7C8CFF),
                            selectedTextColor = Color(0xFF7C8CFF),
                            unselectedIconColor = Color.White.copy(alpha = 0.6f),
                            unselectedTextColor = Color.White.copy(alpha = 0.6f),
                            indicatorColor = Color(0xFF7C8CFF).copy(alpha = 0.16f)
                        )
                    )
                    NavigationBarItem(
                        selected = bottomTab == 1,
                        onClick = { bottomTab = 1 },
                        icon = { Icon(Icons.Default.Newspaper, contentDescription = "Updates") },
                        label = { Text("Updates") },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = Color(0xFF38BDF8),
                            selectedTextColor = Color(0xFF38BDF8),
                            unselectedIconColor = Color.White.copy(alpha = 0.6f),
                            unselectedTextColor = Color.White.copy(alpha = 0.6f),
                            indicatorColor = Color(0xFF38BDF8).copy(alpha = 0.16f)
                        )
                    )
                }
            },
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = Color.Transparent,
                        titleContentColor = Color.White,
                        navigationIconContentColor = Color.White,
                        actionIconContentColor = Color.White
                    ),
                    navigationIcon = {
                        IconButton(onClick = { scope.launch { drawerState.open() } }) {
                            Icon(Icons.Default.Menu, contentDescription = "Recent Results")
                        }
                    },
                    title = {
                        Column {
                            Text("SUMESAI", fontWeight = FontWeight.ExtraBold)
                            Text(
                                text = when {
                                    userName.isNotBlank() -> "Hi, $userName! (Year $userYear)"
                                    userEmail.isNotBlank() -> userEmail
                                    else -> "Welcome! (Year $userYear)"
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
            if (bottomTab == 1) {
                UpdatesFeedScreen(
                    newsUpdates = newsUpdates,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                )
            } else if (bottomTab == 2) {
                LearningScreen(
                    userName = userName,
                    userYear = userYear,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                )
            } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                val oneHourMs = 1L * 60L * 60L * 1000L
                val isAnnouncementActive = announcementText.isNotBlank() &&
                    announcementPublishedAtMs > 0L &&
                    (System.currentTimeMillis() - announcementPublishedAtMs) in 0L..oneHourMs

                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                        .then(
                            if (isAnnouncementActive) {
                                Modifier.shadow(
                                    elevation = 16.dp,
                                    shape = RoundedCornerShape(16.dp),
                                    ambientColor = Color(0xFF2DD4BF),
                                    spotColor = Color(0xFF2DD4BF)
                                )
                            } else {
                                Modifier
                            }
                        ),
                    cornerRadius = 16.dp,
                    borderColor = if (isAnnouncementActive) {
                        Color(0xFF2DD4BF)
                    } else {
                        Color.Unspecified
                    },
                    containerColor = if (isAnnouncementActive) {
                        Color(0xFF0D9488).copy(alpha = 0.26f)
                    } else {
                        Color.Unspecified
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

                val rcInstance = com.google.firebase.remoteconfig.FirebaseRemoteConfig.getInstance()
                val newsText = rcInstance.getString("news_text").trim()
                val newsPublishedAtMs = rcInstance.getLong("news_published_at_ms")
                val isNewsActive = newsText.isNotBlank() && newsPublishedAtMs > 0L

                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    cornerRadius = 16.dp,
                    borderColor = if (isNewsActive) Color(0xFF38BDF8) else Color.Unspecified,
                    containerColor = if (isNewsActive) Color(0xFF0284C7).copy(alpha = 0.22f) else Color.Unspecified,
                    contentPadding = 12.dp
                ) {
                    Column {
                        Text(
                            text = "NEWS UPDATES",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (isNewsActive) Color(0xFF38BDF8) else Color.White.copy(alpha = 0.55f)
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = if (isNewsActive) newsText else "No news updates yet.",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isNewsActive) Color.White else Color.White.copy(alpha = 0.65f)
                        )
                    }
                }

                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    cornerRadius = 16.dp,
                    contentPadding = 10.dp,
                    debossed = true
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

                AnimatedVisibility(visible = showSuggestionTip) {
                    GlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 2.dp),
                        cornerRadius = 12.dp,
                        borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
                        containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.22f),
                        contentPadding = 8.dp
                    ) {
                        Text(
                            text = "↑ Tip: Use this box to send suggestions or feedback to the admin!",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White
                        )
                    }
                }

                TabRow(
                    selectedTabIndex = (activeYearTab - 1).coerceIn(0, 3),
                    containerColor = Color.White.copy(alpha = 0.04f),
                    contentColor = Color.White,
                    indicator = { tabPositions ->
                        TabRowDefaults.SecondaryIndicator(
                            modifier = Modifier.tabIndicatorOffset(tabPositions[(activeYearTab - 1).coerceIn(0, 3)]),
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                ) {
                    listOf("1st Yr", "2nd Yr", "3rd Yr", "4th Yr").forEachIndexed { idx, label ->
                        val yr = idx + 1
                        Tab(
                            selected = activeYearTab == yr,
                            onClick = { activeYearTab = yr },
                            text = { Text(label, style = MaterialTheme.typography.labelMedium) }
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
                    val yearSubjects = remember(subjects, activeYearTab) {
                        subjects.filter { it.year == activeYearTab }
                    }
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
                            if (yearSubjects.isEmpty()) {
                                Box(
                                    Modifier
                                        .fillMaxSize()
                                        .padding(24.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                                        Text(
                                            text = "Content for Year $activeYearTab is not updated yet",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = Color.White
                                        )
                                        Spacer(Modifier.height(6.dp))
                                        Text(
                                            text = "Check back later or request a subject/quiz below.",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = Color.White.copy(alpha = 0.7f)
                                        )
                                        Spacer(Modifier.height(14.dp))
                                        OutlinedButton(
                                            onClick = {
                                                requestInput = ""
                                                requestStatus = null
                                                showRequestDialog = true
                                            },
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Icon(Icons.Default.AddCircleOutline, contentDescription = null)
                                            Spacer(Modifier.width(8.dp))
                                            Text("Request a Subject / Quiz")
                                        }
                                    }
                                }
                            } else {
                                val groups = remember(yearSubjects) { groupSubjectsByCourse(yearSubjects) }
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
                                            onStartQuiz = onStartQuiz,
                                            onRequestClick = {
                                                requestInput = ""
                                                requestStatus = null
                                                showRequestDialog = true
                                            }
                                        )
                                        if (group.groupName.contains("MTH401", ignoreCase = true) ||
                                            group.groupName.contains("MTH 401", ignoreCase = true)
                                        ) {
                                            val problemKey = "MTH401_PROBLEMS"
                                            val problemsExpanded = expandedGroups[problemKey] ?: false
                                            Mth401ProblemBasedDropdownCard(
                                                expanded = problemsExpanded,
                                                onToggleExpand = {
                                                    expandedGroups[problemKey] = !problemsExpanded
                                                }
                                            )
                                        }
                                        val isCseCodingSubject = group.groupName.contains("CSE202", ignoreCase = true) ||
                                            group.groupName.contains("CSE 202", ignoreCase = true) ||
                                            group.groupName.contains("CSE205", ignoreCase = true) ||
                                            group.groupName.contains("CSE 205", ignoreCase = true)
                                        if (isCseCodingSubject) {
                                            val matchingCode = codingProblems.filter { cp ->
                                                group.groupName.replace(" ", "").contains(cp.subjectCode.replace(" ", ""), ignoreCase = true)
                                            }
                                            if (matchingCode.isNotEmpty()) {
                                                val codeKey = "CODING_${group.groupName}"
                                                val codeExpanded = expandedGroups[codeKey] ?: false
                                                CodingProblemsDropdownCard(
                                                    subjectLabel = group.groupName,
                                                    problems = matchingCode,
                                                    expanded = codeExpanded,
                                                    onToggleExpand = { expandedGroups[codeKey] = !codeExpanded },
                                                    onSelectProblem = { selectedCodingProblem = it }
                                                )
                                            }
                                        }
                                    }
                                    val ungroupedCoding = codingProblems.filter { cp ->
                                        activeYearTab == 2 && groups.none { g ->
                                            g.groupName.replace(" ", "").contains(cp.subjectCode.replace(" ", ""), ignoreCase = true)
                                        }
                                    }
                                    if (ungroupedCoding.isNotEmpty()) {
                                        item(key = "CSE_CODING_EXTRA") {
                                            val codeKey = "CODING_CSE_EXTRA"
                                            val codeExpanded = expandedGroups[codeKey] ?: false
                                            CodingProblemsDropdownCard(
                                                subjectLabel = "CSE202 & CSE205 Coding Practice",
                                                problems = ungroupedCoding,
                                                expanded = codeExpanded,
                                                onToggleExpand = { expandedGroups[codeKey] = !codeExpanded },
                                                onSelectProblem = { selectedCodingProblem = it }
                                            )
                                        }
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
    }

    selectedCodingProblem?.let { cp ->
        CodingProblemDialog(
            problem = cp,
            onDismiss = { selectedCodingProblem = null }
        )
    }

    if (showRequestDialog) {
        Dialog(onDismissRequest = { if (!isSendingRequest) showRequestDialog = false }) {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 24.dp,
                containerColor = Color(0xFF141C33),
                contentPadding = 22.dp
            ) {
                Text(
                    text = "Request a Subject / Quiz",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Enter the subject or quiz topic you want us to add.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.75f)
                )
                Spacer(Modifier.height(14.dp))
                OutlinedTextField(
                    value = requestInput,
                    onValueChange = {
                        requestInput = it
                        requestStatus = null
                    },
                    label = { Text("Subject / Quiz Name") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = Color.White.copy(alpha = 0.25f),
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                if (requestStatus != null) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = requestStatus!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
                Spacer(Modifier.height(18.dp))
                Button(
                    onClick = {
                        val txt = requestInput.trim()
                        if (txt.isNotEmpty() && !isSendingRequest) {
                            scope.launch {
                                isSendingRequest = true
                                val res = SheetLogger.sendRequestedContent(
                                    userName = userName,
                                    requestedText = "$txt (Year $activeYearTab)",
                                    resultDetails = lastResultDetails
                                )
                                isSendingRequest = false
                                if (res.isSuccess) {
                                    showRequestDialog = false
                                } else {
                                    requestStatus = "Failed to send request. Try again."
                                }
                            }
                        }
                    },
                    enabled = requestInput.trim().isNotEmpty() && !isSendingRequest,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Text(if (isSendingRequest) "Sending..." else "Send Request")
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
    onStartQuiz: (Subject) -> Unit,
    onRequestClick: () -> Unit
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

                HorizontalDivider(
                    color = Color.White.copy(alpha = 0.12f),
                    modifier = Modifier.padding(vertical = 10.dp)
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onRequestClick() }
                        .padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.AddCircleOutline,
                        contentDescription = "Request a Subject or Quiz",
                        tint = MaterialTheme.colorScheme.secondary
                    )
                    Text(
                        text = "Request a Subject / Quiz",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.secondary
                    )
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

@Composable
private fun Mth401ProblemBasedDropdownCard(
    expanded: Boolean,
    onToggleExpand: () -> Unit
) {
    var activeSolution by remember { mutableStateOf<ProblemQuestion?>(null) }
    val units = remember { mth401ProblemQuestions.groupBy { it.unit } }

    activeSolution?.let { pq ->
        ProblemSolutionWebViewDialog(
            problem = pq,
            onDismiss = { activeSolution = null }
        )
    }

    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onToggleExpand)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "MTH401 - Problem Based Questions",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF93C5FD)
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "${mth401ProblemQuestions.size} 10-mark questions (5 per unit) • Tap to ${if (expanded) "collapse" else "view"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.7f)
                )
            }
            Icon(
                imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                contentDescription = if (expanded) "Collapse" else "Expand",
                tint = Color(0xFF93C5FD)
            )
        }

        AnimatedVisibility(visible = expanded) {
            Column(modifier = Modifier.padding(top = 12.dp)) {
                units.forEach { (unitName, unitQuestions) ->
                    Text(
                        text = unitName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFFDE047),
                        modifier = Modifier.padding(top = 8.dp, bottom = 6.dp)
                    )
                    unitQuestions.forEach { pq ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color.White.copy(alpha = 0.06f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = pq.title,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color.White,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    OutlinedButton(onClick = { activeSolution = pq }) {
                                        Text("Solve")
                                    }
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = pq.question,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.85f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProblemSolutionWebViewDialog(
    problem: ProblemQuestion,
    onDismiss: () -> Unit
) {
    val htmlContent = remember(problem.id) {
        val stepsHtml = problem.steps.mapIndexed { idx, step ->
            val escaped = step
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
            """
            <div class="step-card">
              <div class="step-num">Step ${idx + 1}</div>
              <div class="step-body">$escaped</div>
            </div>
            """.trimIndent()
        }.joinToString("\n")

        val qEscaped = problem.question
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")

        """
        <!DOCTYPE html>
        <html>
        <head>
          <meta charset="utf-8" />
          <meta name="viewport" content="width=device-width, initial-scale=1.0" />
          <link rel="stylesheet" href="https://cdn.jsdelivr.net/npm/katex@0.16.11/dist/katex.min.css" />
          <script src="https://cdn.jsdelivr.net/npm/katex@0.16.11/dist/katex.min.js"></script>
          <script src="https://cdn.jsdelivr.net/npm/katex@0.16.11/dist/contrib/auto-render.min.js"></script>
          <style>
            body {
              margin: 0; padding: 18px;
              font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, sans-serif;
              background: linear-gradient(160deg, #0b1120 0%, #111827 100%);
              color: #e5e7eb;
              line-height: 1.6;
            }
            .badge {
              display: inline-block;
              padding: 4px 10px;
              border-radius: 999px;
              background: rgba(59,130,246,0.2);
              color: #93c5fd;
              font-size: 12px;
              font-weight: 600;
              margin-bottom: 8px;
            }
            h1 { font-size: 18px; margin: 4px 0 10px; color: #ffffff; }
            .question-box {
              background: rgba(255,255,255,0.06);
              border: 1px solid rgba(255,255,255,0.12);
              border-radius: 12px;
              padding: 14px;
              margin-bottom: 16px;
              font-size: 14px;
              color: #f3f4f6;
            }
            .section-title {
              font-size: 13px;
              text-transform: uppercase;
              letter-spacing: 0.08em;
              color: #fde047;
              margin: 12px 0 10px;
              font-weight: 700;
            }
            .step-card {
              background: rgba(16,185,129,0.08);
              border-left: 3px solid #34d399;
              border-radius: 8px;
              padding: 10px 12px;
              margin-bottom: 10px;
            }
            .step-num {
              font-size: 11px;
              font-weight: 700;
              color: #6ee7b7;
              text-transform: uppercase;
              margin-bottom: 4px;
            }
            .step-body { font-size: 14px; color: #ecfdf5; overflow-x: auto; }
            .katex-display { overflow-x: auto; padding: 4px 0; }
          </style>
        </head>
        <body>
          <div class="badge">${problem.unit}</div>
          <h1>${problem.title}</h1>
          <div class="question-box">$qEscaped</div>
          <div class="section-title">Step-by-Step Solution</div>
          $stepsHtml
          <script>
            function renderAllMath() {
              if (typeof renderMathInElement === 'function') {
                renderMathInElement(document.body, {
                  delimiters: [
                    { left: '$$', right: '$$', display: true },
                    { left: '$', right: '$', display: false }
                  ],
                  throwOnError: false
                });
              }
            }
            document.addEventListener('DOMContentLoaded', renderAllMath);
            window.addEventListener('load', renderAllMath);
            renderAllMath();
          </script>
        </body>
        </html>
        """.trimIndent()
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = Color(0xFF0B1120)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Solution",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    OutlinedButton(onClick = onDismiss) {
                        Text("Close")
                    }
                }
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { ctx ->
                        WebView(ctx).apply {
                            settings.javaScriptEnabled = true
                            settings.domStorageEnabled = true
                            webChromeClient = WebChromeClient()
                            webViewClient = WebViewClient()
                            loadDataWithBaseURL(
                                "https://cdn.jsdelivr.net/",
                                htmlContent,
                                "text/html",
                                "UTF-8",
                                null
                            )
                        }
                    }
                )
            }
        }
    }
}

private data class NewsUpdateItem(
    val id: String,
    val title: String,
    val body: String,
    val imageBase64: String,
    val layout: String,
    val align: String,
    val createdAtMs: Long
)

private data class CodingProblemItem(
    val id: String,
    val subjectCode: String,
    val title: String,
    val language: String,
    val difficulty: String,
    val problemStatement: String,
    val sampleInput: String,
    val sampleOutput: String,
    val starterCode: String,
    val solutionCode: String
)

@Composable
private fun UpdatesFeedScreen(
    newsUpdates: List<NewsUpdateItem>,
    modifier: Modifier = Modifier
) {
    val oneDayMs = 24L * 60L * 60L * 1000L
    val nowMs = System.currentTimeMillis()
    val activeUpdates = remember(newsUpdates, nowMs) {
        newsUpdates.filter { it.createdAtMs <= 0L || (nowMs - it.createdAtMs) in 0L..oneDayMs }
    }

    if (activeUpdates.isEmpty()) {
        Box(
            modifier = modifier.padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "No updates published yet.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.72f)
                )
            }
        }
    } else {
        LazyColumn(
            modifier = modifier,
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            items(activeUpdates, key = { it.id }) { item ->
                val textAlign = when (item.align.lowercase()) {
                    "center" -> TextAlign.Center
                    "right" -> TextAlign.End
                    else -> TextAlign.Start
                }
                val hAlign = when (item.align.lowercase()) {
                    "center" -> Alignment.CenterHorizontally
                    "right" -> Alignment.End
                    else -> Alignment.Start
                }
                val bitmap = remember(item.imageBase64) {
                    if (item.imageBase64.isBlank()) null
                    else try {
                        val bytes = Base64.decode(item.imageBase64, Base64.DEFAULT)
                        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
                    } catch (_: Exception) {
                        null
                    }
                }

                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 18.dp,
                    borderColor = Color(0xFF38BDF8).copy(alpha = 0.45f),
                    containerColor = Color(0xFF0F172A).copy(alpha = 0.72f),
                    contentPadding = 14.dp
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = hAlign
                    ) {
                        if (item.layout != "news_only" && bitmap != null) {
                            Image(
                                bitmap = bitmap,
                                contentDescription = item.title.ifBlank { "Update Image" },
                                contentScale = ContentScale.FillWidth,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 260.dp)
                                    .clip(RoundedCornerShape(12.dp))
                            )
                            if (item.layout != "photo_only" && (item.title.isNotBlank() || item.body.isNotBlank())) {
                                Spacer(Modifier.height(10.dp))
                            }
                        }
                        if (item.layout != "photo_only") {
                            if (item.title.isNotBlank()) {
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    textAlign = textAlign,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            if (item.body.isNotBlank()) {
                                if (item.title.isNotBlank()) Spacer(Modifier.height(6.dp))
                                Text(
                                    text = item.body,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color.White.copy(alpha = 0.88f),
                                    textAlign = textAlign,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CodingProblemsDropdownCard(
    subjectLabel: String,
    problems: List<CodingProblemItem>,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onSelectProblem: (CodingProblemItem) -> Unit
) {
    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 20.dp,
        borderColor = Color(0xFF38BDF8).copy(alpha = 0.35f),
        contentPadding = 16.dp
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onToggleExpand() },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "$subjectLabel - Coding Questions",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Spacer(Modifier.height(4.dp))
                    GlassBadge(text = "${problems.size} Coding Problems")
                }
                Icon(
                    imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = if (expanded) "Collapse" else "Expand",
                    tint = Color(0xFF38BDF8)
                )
            }
            AnimatedVisibility(visible = expanded) {
                Column(modifier = Modifier.padding(top = 12.dp)) {
                    problems.forEachIndexed { idx, cp ->
                        if (idx > 0) {
                            HorizontalDivider(
                                color = Color.White.copy(alpha = 0.1f),
                                modifier = Modifier.padding(vertical = 8.dp)
                            )
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelectProblem(cp) }
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = cp.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White
                                )
                                Spacer(Modifier.height(4.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    GlassBadge(text = cp.language)
                                    GlassBadge(text = cp.difficulty.replaceFirstChar { it.uppercase() })
                                }
                            }
                            Icon(
                                imageVector = Icons.Default.Code,
                                contentDescription = "Open Problem",
                                tint = Color(0xFF38BDF8)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CodingProblemDialog(
    problem: CodingProblemItem,
    onDismiss: () -> Unit
) {
    var userCode by remember(problem.id) { mutableStateOf(problem.starterCode) }
    var showSolution by remember(problem.id) { mutableStateOf(false) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = Color(0xFF0B1120)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${problem.subjectCode} • ${problem.language}",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color(0xFF38BDF8),
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = problem.title,
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    OutlinedButton(onClick = onDismiss) { Text("Close") }
                }
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = problem.problemStatement,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White
                    )
                    if (problem.sampleInput.isNotBlank() || problem.sampleOutput.isNotBlank()) {
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = "Sample Input:\n${problem.sampleInput}\n\nSample Output:\n${problem.sampleOutput}",
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = FontFamily.Monospace,
                            color = Color(0xFF93C5FD)
                        )
                    }
                }
                Text(
                    text = "Your Code",
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold
                )
                OutlinedTextField(
                    value = userCode,
                    onValueChange = { userCode = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 140.dp),
                    textStyle = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = FontFamily.Monospace,
                        color = Color.White
                    ),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color(0xFF38BDF8),
                        unfocusedBorderColor = Color.White.copy(alpha = 0.2f),
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White
                    )
                )
                Button(
                    onClick = { showSolution = !showSolution },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (showSolution) "Hide Solution" else "Show Solution")
                }
                if (showSolution) {
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        borderColor = Color(0xFF34D399).copy(alpha = 0.5f)
                    ) {
                        Text(
                            text = problem.solutionCode,
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = FontFamily.Monospace,
                            color = Color(0xFFA7F3D0)
                        )
                    }
                }
            }
        }
    }
}
