package com.syllabusquiz.app

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.remoteconfig.ConfigUpdate
import com.google.firebase.remoteconfig.ConfigUpdateListener
import com.google.firebase.remoteconfig.FirebaseRemoteConfig
import com.google.firebase.remoteconfig.FirebaseRemoteConfigException
import com.google.firebase.remoteconfig.remoteConfigSettings
import com.syllabusquiz.app.analytics.SheetLogger
import com.syllabusquiz.app.notifications.GreetingNotificationScheduler
import com.syllabusquiz.app.config.FeatureFlags
import com.syllabusquiz.app.data.AnswerReviewItem
import com.syllabusquiz.app.data.LocalResultStore
import com.syllabusquiz.app.data.SavedQuizResult
import com.syllabusquiz.app.data.Subject
import com.syllabusquiz.app.ui.components.GlassCard
import com.syllabusquiz.app.ui.components.GlassyBackground
import com.syllabusquiz.app.ui.components.MadeBySumesWatermark
import com.syllabusquiz.app.ui.screens.AuthScreen
import com.syllabusquiz.app.ui.screens.IntroScreen
import com.syllabusquiz.app.ui.screens.QuizScreen
import com.syllabusquiz.app.ui.screens.ResultScreen
import com.syllabusquiz.app.ui.screens.SubjectsScreen
import com.syllabusquiz.app.ui.theme.SumesaiTheme
import com.syllabusquiz.app.update.InAppUpdater
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

sealed class AppDestination {
    data object Intro : AppDestination()
    data object Auth : AppDestination()
    data object Subjects : AppDestination()
    data class Quiz(val subject: Subject) : AppDestination()
    data class Result(
        val subjectName: String,
        val correctCount: Int,
        val wrongCount: Int,
        val total: Int,
        val negativeMarking: Boolean,
        val reviewItems: List<AnswerReviewItem>
    ) : AppDestination()
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.setFlags(
            WindowManager.LayoutParams.FLAG_SECURE,
            WindowManager.LayoutParams.FLAG_SECURE
        )
        enableEdgeToEdge()
        val prefs = getSharedPreferences("sumesaimcqs_prefs", Context.MODE_PRIVATE)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
                if (granted) GreetingNotificationScheduler.scheduleDailyGreetings(this)
            }.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            GreetingNotificationScheduler.scheduleDailyGreetings(this)
        }
        val auth = FirebaseAuth.getInstance()
        val db = FirebaseFirestore.getInstance()
        val remoteConfig = FirebaseRemoteConfig.getInstance().apply {
            setConfigSettingsAsync(
                remoteConfigSettings {
                    minimumFetchIntervalInSeconds = 5
                }
            )
            setDefaultsAsync(R.xml.remote_config_defaults)
        }

        setContent {
            var flags by remember { mutableStateOf(FeatureFlags.fromRemoteConfig(remoteConfig)) }
            SumesaiTheme(themeKey = flags) {
                var savedUserName by remember { mutableStateOf(prefs.getString("user_name", "").orEmpty()) }
                var savedUserYear by remember { mutableIntStateOf(prefs.getInt("user_year", 0)) }
                var lastResultDetails by remember { mutableStateOf(prefs.getString("last_result_details", "").orEmpty()) }
                var savedResults24h by remember { mutableStateOf(LocalResultStore.loadValidResults(prefs)) }
                var nameInput by remember { mutableStateOf("") }
                var selectedYearInput by remember { mutableIntStateOf(1) }
                var destination by remember {
                    mutableStateOf<AppDestination>(AppDestination.Intro)
                }
                var dismissUpdateDialog by remember { mutableStateOf(false) }
                var isDownloadingUpdate by remember { mutableStateOf(false) }
                var downloadProgress by remember { mutableIntStateOf(0) }
                var updateError by remember { mutableStateOf<String?>(null) }
                val context = LocalContext.current
                val scope = rememberCoroutineScope()

                DisposableEffect(remoteConfig) {
                    remoteConfig.fetchAndActivate().addOnCompleteListener {
                        flags = FeatureFlags.fromRemoteConfig(remoteConfig)
                    }
                    val registration = remoteConfig.addOnConfigUpdateListener(object : ConfigUpdateListener {
                        override fun onUpdate(configUpdate: ConfigUpdate) {
                            remoteConfig.activate().addOnCompleteListener {
                                flags = FeatureFlags.fromRemoteConfig(remoteConfig)
                            }
                        }

                        override fun onError(error: FirebaseRemoteConfigException) = Unit
                    })
                    onDispose { registration.remove() }
                }

                LaunchedEffect(remoteConfig) {
                    while (true) {
                        delay(5_000L)
                        remoteConfig.fetchAndActivate().addOnCompleteListener {
                            flags = FeatureFlags.fromRemoteConfig(remoteConfig)
                        }
                    }
                }

                GlassyBackground(modifier = Modifier.fillMaxSize()) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .statusBarsPadding()
                            .navigationBarsPadding()
                    ) {
                        Box(modifier = Modifier.weight(1f)) {
                            when (val current = destination) {
                                is AppDestination.Intro -> {
                                    IntroScreen(
                                        onFinished = {
                                            destination = if (!flags.requireLogin || auth.currentUser != null) {
                                                AppDestination.Subjects
                                            } else {
                                                AppDestination.Auth
                                            }
                                        }
                                    )
                                }
                                is AppDestination.Auth -> {
                                    AuthScreen(
                                        auth = auth,
                                        db = db,
                                        onAuthenticated = { destination = AppDestination.Subjects }
                                    )
                                }
                                is AppDestination.Subjects -> {
                                    SubjectsScreen(
                                        db = db,
                                        prefs = prefs,
                                        uid = auth.currentUser?.uid.orEmpty(),
                                        userEmail = auth.currentUser?.email.orEmpty(),
                                        userName = savedUserName,
                                        userYear = if (savedUserYear in 1..4) savedUserYear else 1,
                                        lastResultDetails = lastResultDetails,
                                        savedResults24h = savedResults24h,
                                        showAttemptsTab = flags.showAttemptsTab,
                                        announcementText = flags.announcementText,
                                        announcementPublishedAtMs = flags.announcementPublishedAtMs,
                                        onStartQuiz = { subject ->
                                            destination = AppDestination.Quiz(subject)
                                        },
                                        onSignOut = {
                                            auth.signOut()
                                            destination = AppDestination.Auth
                                        }
                                    )
                                }
                                is AppDestination.Quiz -> {
                                    QuizScreen(
                                        db = db,
                                        uid = auth.currentUser?.uid.orEmpty(),
                                        subject = current.subject,
                                        enableNegativeMarkingPrompt = flags.enableNegativeMarkingPrompt,
                                        showExplanation = flags.showExplanation,
                                        onBack = { destination = AppDestination.Subjects },
                                        onQuizCompleted = { correctCount, wrongCount, total, negativeMarking, reviewItems ->
                                            val penalty = if (negativeMarking) wrongCount * 0.25 else 0.0
                                            val netScore = correctCount - penalty
                                            val pct = if (total > 0) {
                                                ((netScore / total.toDouble()) * 100.0).toInt().coerceIn(0, 100)
                                            } else {
                                                0
                                            }
                                            val summary = "${current.subject.name}: $correctCount/$total ($pct%, neg=$negativeMarking)"
                                            prefs.edit().putString("last_result_details", summary).apply()
                                            lastResultDetails = summary
                                            val scoreLabel = if (netScore % 1.0 == 0.0) {
                                                "${netScore.toInt()} / $total"
                                            } else {
                                                String.format("%.2f / %d", netScore, total)
                                            }
                                            LocalResultStore.saveResult(
                                                prefs,
                                                SavedQuizResult(
                                                    subjectName = current.subject.name,
                                                    scoreText = scoreLabel,
                                                    percentage = pct,
                                                    timestampMs = System.currentTimeMillis()
                                                )
                                            )
                                            savedResults24h = LocalResultStore.loadValidResults(prefs)
                                            scope.launch {
                                                SheetLogger.logQuizResult(
                                                    userName = savedUserName,
                                                    subjectName = current.subject.name,
                                                    correctCount = correctCount,
                                                    wrongCount = wrongCount,
                                                    totalQuestions = total,
                                                    netScore = netScore,
                                                    percentage = pct,
                                                    negativeMarking = negativeMarking
                                                )
                                            }
                                            destination = AppDestination.Result(
                                                subjectName = current.subject.name,
                                                correctCount = correctCount,
                                                wrongCount = wrongCount,
                                                total = total,
                                                negativeMarking = negativeMarking,
                                                reviewItems = reviewItems
                                            )
                                        }
                                    )
                                }
                                is AppDestination.Result -> {
                                    ResultScreen(
                                        subjectName = current.subjectName,
                                        correctCount = current.correctCount,
                                        wrongCount = current.wrongCount,
                                        totalQuestions = current.total,
                                        negativeMarking = current.negativeMarking,
                                        reviewItems = current.reviewItems,
                                        showProjectedGrade = flags.showProjectedGrade,
                                        showHinglishRoast = flags.showHinglishRoast,
                                        showExplanation = flags.showExplanation,
                                        onBackToSubjects = { destination = AppDestination.Subjects }
                                    )
                                }
                            }
                        }
                        if (flags.showWatermark) {
                            MadeBySumesWatermark()
                        }
                    }

                    if ((savedUserName.isBlank() || savedUserYear !in 1..4) && destination !is AppDestination.Intro) {
                        Dialog(
                            onDismissRequest = {},
                            properties = DialogProperties(
                                dismissOnBackPress = false,
                                dismissOnClickOutside = false
                            )
                        ) {
                            GlassCard(
                                modifier = Modifier.fillMaxWidth(),
                                cornerRadius = 24.dp,
                                containerColor = Color(0xFF141C33),
                                contentPadding = 22.dp
                            ) {
                                Text(
                                    text = "Welcome to SUMESAI!",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = "Enter your name and year once to personalize your quizzes.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color.White.copy(alpha = 0.78f)
                                )
                                Spacer(Modifier.height(14.dp))
                                OutlinedTextField(
                                    value = nameInput,
                                    onValueChange = { nameInput = it },
                                    label = { Text("Your Name") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                                        unfocusedBorderColor = Color.White.copy(alpha = 0.25f),
                                        focusedTextColor = Color.White,
                                        unfocusedTextColor = Color.White,
                                        focusedLabelColor = MaterialTheme.colorScheme.primary,
                                        unfocusedLabelColor = Color.White.copy(alpha = 0.65f)
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Spacer(Modifier.height(14.dp))
                                Text(
                                    text = "Select Your Year",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White.copy(alpha = 0.8f)
                                )
                                Spacer(Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    listOf(1 to "1st", 2 to "2nd", 3 to "3rd", 4 to "4th").forEach { (yr, label) ->
                                        FilterChip(
                                            selected = selectedYearInput == yr,
                                            onClick = { selectedYearInput = yr },
                                            label = { Text(label) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                                selectedLabelColor = Color.White
                                            ),
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                                Spacer(Modifier.height(18.dp))
                                Button(
                                    onClick = {
                                        val clean = nameInput.trim().ifBlank { savedUserName }
                                        if (clean.isNotEmpty()) {
                                            prefs.edit()
                                                .putString("user_name", clean)
                                                .putInt("user_year", selectedYearInput)
                                                .apply()
                                            savedUserName = clean
                                            savedUserYear = selectedYearInput
                                        }
                                    },
                                    enabled = nameInput.trim().isNotEmpty() || savedUserName.isNotBlank(),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                ) {
                                    Text("Continue", fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }

                    val hasUpdate = flags.latestVersionCode > BuildConfig.VERSION_CODE &&
                        flags.updateApkUrl.isNotBlank() &&
                        destination !is AppDestination.Intro &&
                        (!dismissUpdateDialog || flags.forceUpdate)

                    LaunchedEffect(flags.latestVersionCode) {
                        if (flags.latestVersionCode > BuildConfig.VERSION_CODE &&
                            flags.updateApkUrl.isNotBlank() &&
                            prefs.getLong("notified_update_code", 0L) < flags.latestVersionCode
                        ) {
                            prefs.edit().putLong("notified_update_code", flags.latestVersionCode).apply()
                            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                            val channelId = "sumesai_app_updates"
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                manager.createNotificationChannel(
                                    NotificationChannel(channelId, "App Updates", NotificationManager.IMPORTANCE_DEFAULT)
                                )
                            }
                            val openIntent = Intent(context, MainActivity::class.java).apply {
                                this.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                            }
                            val pendingOpen = PendingIntent.getActivity(
                                context,
                                4001,
                                openIntent,
                                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                            )
                            val notif = NotificationCompat.Builder(context, channelId)
                                .setSmallIcon(R.mipmap.ic_launcher)
                                .setContentTitle("SUMESAI Update Available (v${flags.latestVersionName})")
                                .setContentText("A new update is released! Tap to open SUMESAI and update.")
                                .setAutoCancel(true)
                                .setContentIntent(pendingOpen)
                                .build()
                            manager.notify(4001, notif)
                        }
                    }

                    if (hasUpdate) {
                        Dialog(
                            onDismissRequest = {
                                if (!flags.forceUpdate && !isDownloadingUpdate) {
                                    dismissUpdateDialog = true
                                }
                            },
                            properties = DialogProperties(
                                dismissOnBackPress = !flags.forceUpdate && !isDownloadingUpdate,
                                dismissOnClickOutside = !flags.forceUpdate && !isDownloadingUpdate
                            )
                        ) {
                            GlassCard(
                                modifier = Modifier.fillMaxWidth(),
                                cornerRadius = 24.dp,
                                containerColor = Color(0xFF141C33),
                                contentPadding = 22.dp
                            ) {
                                Text(
                                    text = "Update Available (v${flags.latestVersionName})",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = "A new update for sumesaimcqs is available. Tap Yes to update now.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color.White.copy(alpha = 0.8f)
                                )
                                if (isDownloadingUpdate) {
                                    Spacer(Modifier.height(16.dp))
                                    LinearProgressIndicator(
                                        progress = { downloadProgress / 100f },
                                        color = MaterialTheme.colorScheme.secondary,
                                        trackColor = Color.White.copy(alpha = 0.14f),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(6.dp)
                                            .clip(RoundedCornerShape(50))
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = "Downloading update... $downloadProgress%",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                }
                                if (updateError != null) {
                                    Spacer(Modifier.height(10.dp))
                                    Text(
                                        text = updateError!!,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                }
                                Spacer(Modifier.height(18.dp))
                                Button(
                                    onClick = {
                                        scope.launch {
                                            isDownloadingUpdate = true
                                            updateError = null
                                            downloadProgress = 0
                                            val res = InAppUpdater.downloadAndInstallApk(
                                                context = context,
                                                apkUrl = flags.updateApkUrl,
                                                onProgress = { downloadProgress = it }
                                            )
                                            isDownloadingUpdate = false
                                            res.onFailure {
                                                updateError = it.localizedMessage ?: "Failed to download update"
                                            }
                                        }
                                    },
                                    enabled = !isDownloadingUpdate,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                ) {
                                    Text(if (isDownloadingUpdate) "Downloading..." else "Yes, Update Now")
                                }
                                if (!flags.forceUpdate && !isDownloadingUpdate) {
                                    Spacer(Modifier.height(8.dp))
                                    OutlinedButton(
                                        onClick = { dismissUpdateDialog = true },
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(46.dp)
                                    ) {
                                        Text("Later")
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
