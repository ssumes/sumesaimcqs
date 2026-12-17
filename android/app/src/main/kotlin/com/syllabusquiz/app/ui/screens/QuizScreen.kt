package com.syllabusquiz.app.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.syllabusquiz.app.data.AnswerReviewItem
import com.syllabusquiz.app.data.Question
import com.syllabusquiz.app.data.Subject
import com.syllabusquiz.app.ui.components.GlassCard
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuizScreen(
    db: FirebaseFirestore,
    uid: String,
    subject: Subject,
    enableNegativeMarkingPrompt: Boolean = true,
    showExplanation: Boolean = true,
    onBack: () -> Unit,
    onQuizCompleted: (correctCount: Int, wrongCount: Int, total: Int, negativeMarking: Boolean, reviewItems: List<AnswerReviewItem>) -> Unit
) {
    var questions by remember { mutableStateOf<List<Question>>(emptyList()) }
    var attemptId by remember { mutableStateOf<String?>(null) }
    var negativeMarking by remember { mutableStateOf<Boolean?>(null) }
    var currentIndex by remember { mutableIntStateOf(0) }
    val selectedAnswers = remember { mutableStateMapOf<String, String>() }
    var isLoading by remember { mutableStateOf(true) }
    var isSubmitting by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var appLeaveCount by remember { mutableIntStateOf(0) }
    var showLeaveWarningDialog by remember { mutableStateOf(false) }
    var testCancelledByLeave by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner, negativeMarking, isLoading, testCancelledByLeave) {
        val observer = LifecycleEventObserver { _, event ->
            val quizActive = !isLoading && negativeMarking != null && !testCancelledByLeave
            if (quizActive && event == Lifecycle.Event.ON_STOP) {
                appLeaveCount += 1
                if (appLeaveCount > 5) {
                    testCancelledByLeave = true
                    showLeaveWarningDialog = false
                } else {
                    showLeaveWarningDialog = true
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    if (testCancelledByLeave) {
        AlertDialog(
            onDismissRequest = {},
            title = { Text("Test Cancelled", fontWeight = FontWeight.Bold) },
            text = {
                Text("You left the app more than 5 times during the test. Your test has been cancelled.")
            },
            confirmButton = {
                Button(onClick = onBack) {
                    Text("Exit Test")
                }
            }
        )
    } else if (showLeaveWarningDialog) {
        AlertDialog(
            onDismissRequest = { showLeaveWarningDialog = false },
            title = { Text("Warning ($appLeaveCount/5)", fontWeight = FontWeight.Bold) },
            text = {
                Text("Do not leave the app during the test. Leaving more than 5 times will cancel your test.")
            },
            confirmButton = {
                Button(onClick = { showLeaveWarningDialog = false }) {
                    Text("Continue Test")
                }
            }
        )
    }

    fun startQuiz(useNegativeMarking: Boolean) {
        negativeMarking = useNegativeMarking
        if (questions.isNotEmpty() && uid.isNotBlank()) {
            scope.launch {
                runCatching {
                    val attemptRef = db.collection("users")
                        .document(uid)
                        .collection("attempts")
                        .document()
                    attemptRef.set(
                        mapOf(
                            "subjectId" to subject.id,
                            "subjectName" to subject.name,
                            "score" to 0,
                            "totalQuestions" to questions.size,
                            "completed" to false,
                            "startedAt" to FieldValue.serverTimestamp(),
                            "answers" to emptyMap<String, String>()
                        )
                    ).await()
                    attemptId = attemptRef.id
                }
            }
        }
    }

    LaunchedEffect(subject.id) {
        isLoading = true
        error = null
        try {
            val snap = db.collection("subjects")
                .document(subject.id)
                .collection("questions")
                .orderBy("questionNumber", Query.Direction.ASCENDING)
                .limit(60)
                .get()
                .await()

            questions = snap.documents.map { doc ->
                Question(
                    id = doc.id,
                    questionNumber = (doc.getLong("questionNumber") ?: 0L).toInt(),
                    prompt = doc.getString("prompt").orEmpty(),
                    optionA = doc.getString("optionA").orEmpty(),
                    optionB = doc.getString("optionB").orEmpty(),
                    optionC = doc.getString("optionC").orEmpty(),
                    optionD = doc.getString("optionD").orEmpty(),
                    correctOption = doc.getString("correctOption") ?: "A",
                    explanation = doc.getString("explanation").orEmpty(),
                    difficulty = doc.getString("difficulty") ?: "medium"
                )
            }
            if (!enableNegativeMarkingPrompt && questions.isNotEmpty() && negativeMarking == null) {
                startQuiz(useNegativeMarking = false)
            }
        } catch (e: Exception) {
            error = e.localizedMessage ?: "Failed to load quiz"
        } finally {
            isLoading = false
        }
    }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White
                ),
                title = { Text(subject.name, maxLines = 1, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when {
                isLoading -> {
                    CircularProgressIndicator(
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
                error != null -> {
                    GlassCard(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(24.dp)
                    ) {
                        Text(text = error!!, color = MaterialTheme.colorScheme.error)
                    }
                }
                questions.isEmpty() -> {
                    GlassCard(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(24.dp)
                    ) {
                        Text(
                            text = "No questions found for this subject yet.",
                            color = Color.White
                        )
                    }
                }
                negativeMarking == null -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        GlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            cornerRadius = 24.dp,
                            contentPadding = 22.dp
                        ) {
                            Text(
                                text = "Choose Marking Scheme",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = "Would you like to attempt ${subject.name} (${questions.size} MCQs) with -0.25 negative marking?",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.78f)
                            )
                            Spacer(Modifier.height(12.dp))
                            Text(
                                text = "• With -0.25 marking: +1 for correct, -0.25 for each wrong answer\n• Standard mode: +1 for correct, 0 for wrong answers",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.65f)
                            )
                            Spacer(Modifier.height(22.dp))
                            Button(
                                onClick = { startQuiz(useNegativeMarking = true) },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                            ) {
                                Text("Yes, Start with -0.25 Marking", fontWeight = FontWeight.SemiBold)
                            }
                            Spacer(Modifier.height(10.dp))
                            OutlinedButton(
                                onClick = { startQuiz(useNegativeMarking = false) },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                            ) {
                                Text("No, Standard Marking (+1 / 0)")
                            }
                        }
                    }
                }
                else -> {
                    val useNeg = negativeMarking == true
                    val question = questions[currentIndex]
                    val selected = selectedAnswers[question.id]
                    val progress = (currentIndex + 1).toFloat() / questions.size.toFloat()

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp)
                            .verticalScroll(rememberScrollState())
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Question ${currentIndex + 1} of ${questions.size}" +
                                    if (useNeg) "  •  -0.25" else "",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.secondary
                            )
                            Text(
                                text = "Answered: ${selectedAnswers.size}/${questions.size}",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White.copy(alpha = 0.65f)
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        LinearProgressIndicator(
                            progress = { progress },
                            color = MaterialTheme.colorScheme.secondary,
                            trackColor = Color.White.copy(alpha = 0.14f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(50))
                        )
                        Spacer(Modifier.height(18.dp))

                        GlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            cornerRadius = 20.dp,
                            contentPadding = 18.dp
                        ) {
                            Text(
                                text = question.prompt,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White
                            )
                        }
                        Spacer(Modifier.height(16.dp))

                        val options = listOf(
                            "A" to question.optionA,
                            "B" to question.optionB,
                            "C" to question.optionC,
                            "D" to question.optionD
                        )

                        options.forEach { (letter, text) ->
                            val isSelected = selected == letter

                            val borderColor = if (isSelected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                Color.Unspecified
                            }
                            val containerColor = if (isSelected) {
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.20f)
                            } else {
                                Color.Unspecified
                            }

                            GlassCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 5.dp)
                                    .clickable(enabled = !isSubmitting) {
                                        selectedAnswers[question.id] = letter
                                        val currentAttemptId = attemptId
                                        if (currentAttemptId != null && uid.isNotBlank()) {
                                            scope.launch {
                                                runCatching {
                                                    db.collection("users")
                                                        .document(uid)
                                                        .collection("attempts")
                                                        .document(currentAttemptId)
                                                        .update("answers.${question.id}", letter)
                                                        .await()
                                                }
                                            }
                                        }
                                    },
                                cornerRadius = 16.dp,
                                borderColor = borderColor,
                                containerColor = containerColor,
                                contentPadding = 14.dp,
                                debossed = isSelected
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "$letter.",
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.padding(end = 10.dp)
                                    )
                                    Text(
                                        text = text,
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = Color.White
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(22.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            OutlinedButton(
                                onClick = { if (currentIndex > 0) currentIndex-- },
                                enabled = currentIndex > 0 && !isSubmitting,
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Previous")
                            }

                            if (currentIndex < questions.lastIndex) {
                                Button(
                                    onClick = { currentIndex++ },
                                    enabled = !isSubmitting,
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text("Next")
                                }
                            } else {
                                Button(
                                    onClick = {
                                        scope.launch {
                                            isSubmitting = true
                                            val correctCount = questions.count { q ->
                                                selectedAnswers[q.id]?.equals(q.correctOption, ignoreCase = true) == true
                                            }
                                            val wrongCount = questions.count { q ->
                                                val ans = selectedAnswers[q.id]
                                                ans != null && !ans.equals(q.correctOption, ignoreCase = true)
                                            }
                                            val netDouble = if (useNeg) {
                                                correctCount - (wrongCount * 0.25)
                                            } else {
                                                correctCount.toDouble()
                                            }
                                            val persistedScore = netDouble.roundToInt().coerceIn(0, questions.size)

                                            val currentAttemptId = attemptId
                                            if (currentAttemptId != null && uid.isNotBlank()) {
                                                runCatching {
                                                    db.collection("users")
                                                        .document(uid)
                                                        .collection("attempts")
                                                        .document(currentAttemptId)
                                                        .update(
                                                            mapOf(
                                                                "score" to persistedScore,
                                                                "completed" to true,
                                                                "completedAt" to FieldValue.serverTimestamp()
                                                            )
                                                        )
                                                        .await()
                                                }
                                            }
                                            val reviewItems = questions.map { q ->
                                                val sel = selectedAnswers[q.id]
                                                val isRight = sel?.equals(q.correctOption, ignoreCase = true) == true
                                                fun optionText(letter: String?): String? = when (letter?.uppercase()) {
                                                    "A" -> q.optionA
                                                    "B" -> q.optionB
                                                    "C" -> q.optionC
                                                    "D" -> q.optionD
                                                    else -> null
                                                }
                                                AnswerReviewItem(
                                                    questionNumber = q.questionNumber,
                                                    prompt = q.prompt,
                                                    selectedOption = sel,
                                                    selectedText = optionText(sel),
                                                    correctOption = q.correctOption.uppercase(),
                                                    correctText = optionText(q.correctOption).orEmpty(),
                                                    isCorrect = isRight,
                                                    explanation = q.explanation
                                                )
                                            }
                                            isSubmitting = false
                                            onQuizCompleted(correctCount, wrongCount, questions.size, useNeg, reviewItems)
                                        }
                                    },
                                    enabled = !isSubmitting,
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text(if (isSubmitting) "Submitting..." else "Finish Quiz")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
