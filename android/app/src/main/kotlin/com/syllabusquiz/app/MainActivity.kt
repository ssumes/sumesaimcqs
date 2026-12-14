package com.syllabusquiz.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.remoteconfig.ConfigUpdate
import com.google.firebase.remoteconfig.ConfigUpdateListener
import com.google.firebase.remoteconfig.FirebaseRemoteConfig
import com.google.firebase.remoteconfig.FirebaseRemoteConfigException
import com.google.firebase.remoteconfig.remoteConfigSettings
import com.syllabusquiz.app.config.FeatureFlags
import com.syllabusquiz.app.data.Subject
import com.syllabusquiz.app.ui.components.GlassyBackground
import com.syllabusquiz.app.ui.components.MadeBySumesWatermark
import com.syllabusquiz.app.ui.screens.AuthScreen
import com.syllabusquiz.app.ui.screens.IntroScreen
import com.syllabusquiz.app.ui.screens.QuizScreen
import com.syllabusquiz.app.ui.screens.ResultScreen
import com.syllabusquiz.app.ui.screens.SubjectsScreen
import com.syllabusquiz.app.ui.theme.SumesaiTheme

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
        val negativeMarking: Boolean
    ) : AppDestination()
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val auth = FirebaseAuth.getInstance()
        val db = FirebaseFirestore.getInstance()
        val remoteConfig = FirebaseRemoteConfig.getInstance().apply {
            setConfigSettingsAsync(
                remoteConfigSettings {
                    minimumFetchIntervalInSeconds = 60
                }
            )
            setDefaultsAsync(R.xml.remote_config_defaults)
        }

        setContent {
            SumesaiTheme {
                var flags by remember { mutableStateOf(FeatureFlags.fromRemoteConfig(remoteConfig)) }
                var destination by remember {
                    mutableStateOf<AppDestination>(AppDestination.Intro)
                }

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
                                        uid = auth.currentUser?.uid.orEmpty(),
                                        userEmail = auth.currentUser?.email.orEmpty(),
                                        showAttemptsTab = flags.showAttemptsTab,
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
                                        onQuizCompleted = { correctCount, wrongCount, total, negativeMarking ->
                                            destination = AppDestination.Result(
                                                subjectName = current.subject.name,
                                                correctCount = correctCount,
                                                wrongCount = wrongCount,
                                                total = total,
                                                negativeMarking = negativeMarking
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
                                        showProjectedGrade = flags.showProjectedGrade,
                                        showHinglishRoast = flags.showHinglishRoast,
                                        onBackToSubjects = { destination = AppDestination.Subjects }
                                    )
                                }
                            }
                        }
                        if (flags.showWatermark) {
                            MadeBySumesWatermark()
                        }
                    }
                }
            }
        }
    }
}
