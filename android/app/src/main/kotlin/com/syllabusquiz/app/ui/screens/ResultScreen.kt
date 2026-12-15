package com.syllabusquiz.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.syllabusquiz.app.data.AnswerReviewItem
import com.syllabusquiz.app.ui.components.GlassCard
import java.util.Locale
import kotlin.math.roundToInt

private data class ProjectedGrade(
    val grade: String,
    val label: String,
    val message: String,
    val hinglishRoast: String,
    val tanglishRoast: String,
    val color: Color
)

private fun calculateProjectedGrade(percentage: Int): ProjectedGrade = when {
    percentage >= 90 -> ProjectedGrade(
        grade = "O",
        label = "Outstanding",
        message = "Exceptional mastery! If you perform like this in the end-term, you are on track for an O grade.",
        hinglishRoast = "Arre topper saab! Question paper leak kiya tha kya? Sharma ji ka beta bhi sharma gaya aaj toh!",
        tanglishRoast = "Enna thalaiva! Question paper leak pannitiya enna? Topper range-ku mass kaatita!",
        color = Color(0xFF22C55E)
    )
    percentage >= 80 -> ProjectedGrade(
        grade = "A+",
        label = "Excellent",
        message = "Strong conceptual clarity! Performing at this level in the end-term projects an A+ grade.",
        hinglishRoast = "Badiya hai boss! Bas thoda aur effort aur log sach mein genius samajhne lagenge!",
        tanglishRoast = "Semma mass boss! Konjam extra push kudutha namma ooru genius nu solluvaanga!",
        color = Color(0xFF2DD4BF)
    )
    percentage >= 70 -> ProjectedGrade(
        grade = "A",
        label = "Very Good",
        message = "Solid performance! Keep this up for an A grade—or review a few tricky topics for A+.",
        hinglishRoast = "Theek-thaak hai, par itne mein sirf pass-time izzat milti hai, zyada flex mat karna!",
        tanglishRoast = "Paravailla thambi, aana idha vechu romba scene podadha... innum konjam padikanum!",
        color = Color(0xFF60A5FA)
    )
    percentage >= 60 -> ProjectedGrade(
        grade = "B+",
        label = "Good",
        message = "Good baseline! Performing like this in the end-term projects a B+ grade.",
        hinglishRoast = "Bhai, 'bas pass hona hai' mindset se upar utho... syllabus ka sirf trailer dekha tha kya?",
        tanglishRoast = "Machi, 'just pass aana podhum' mindset-la irundhu veliya vaa... syllabus trailer mattum dhaan paathiya?",
        color = Color(0xFF818CF8)
    )
    percentage >= 50 -> ProjectedGrade(
        grade = "B",
        label = "Above Average",
        message = "Moderate readiness. This pace projects a B grade—revisit weak units to boost your score.",
        hinglishRoast = "Aadhe tukke aur aadhi duaaon pe chal rahi hai padhai! End-term mein Bhagwan bharose mat jaana.",
        tanglishRoast = "Paathi bit-u paathi luck-la odudhu padippu! End-term-la kadavul bharosai-la pogaadha!",
        color = Color(0xFFFBBF24)
    )
    percentage >= 40 -> ProjectedGrade(
        grade = "C",
        label = "Average (Pass)",
        message = "Borderline pass level (C grade projected). Practice more application-based MCQs before end-term.",
        hinglishRoast = "Boundary line pe dance kar rahe ho bhai! Ek galat option aur seedha backlog ka swagat!",
        tanglishRoast = "Border-la dance aaditu irukka machi! Oru thappu option-naale arrear welcome pannidum!",
        color = Color(0xFFFB923C)
    )
    else -> ProjectedGrade(
        grade = "F",
        label = "Needs Improvement",
        message = "Below passing threshold if repeated in the end-term. Revise all syllabus units and retry!",
        hinglishRoast = "Bhai tune syllabus khola bhi tha ya sirf app ka intro dekhne aaya tha? Kitab utha le, abhi bhi time hai!",
        tanglishRoast = "Dei, syllabus-a open panniyavadhu paathiya illa app intro paaka vandhiya? Book-a edu da, innum time irukku!",
        color = Color(0xFFF87171)
    )
}

private fun formatScore(value: Double): String {
    return if (value % 1.0 == 0.0) {
        value.toInt().toString()
    } else {
        String.format(Locale.US, "%.2f", value).trimEnd('0').trimEnd('.')
    }
}

@Composable
fun ResultScreen(
    subjectName: String,
    correctCount: Int,
    wrongCount: Int,
    totalQuestions: Int,
    negativeMarking: Boolean,
    reviewItems: List<AnswerReviewItem> = emptyList(),
    showProjectedGrade: Boolean = true,
    showHinglishRoast: Boolean = true,
    showExplanation: Boolean = true,
    onBackToSubjects: () -> Unit
) {
    val penalty = if (negativeMarking) wrongCount * 0.25 else 0.0
    val netScore = correctCount - penalty
    val percentage = if (totalQuestions > 0) {
        ((netScore / totalQuestions.toDouble()) * 100.0).roundToInt().coerceIn(0, 100)
    } else {
        0
    }
    val projected = calculateProjectedGrade(percentage)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Quiz Completed!",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.ExtraBold,
            color = Color.White
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = subjectName,
            style = MaterialTheme.typography.titleMedium,
            color = Color.White.copy(alpha = 0.72f)
        )
        Spacer(Modifier.height(20.dp))

        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 24.dp,
            contentPadding = 22.dp
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "${formatScore(netScore)} / $totalQuestions",
                    style = MaterialTheme.typography.displayMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "$percentage% Net Accuracy",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.secondary
                )
                if (negativeMarking) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "Correct: +$correctCount  |  Wrong: $wrongCount (-${formatScore(penalty)})",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.72f),
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        if (showProjectedGrade) {
            Spacer(Modifier.height(14.dp))

            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 24.dp,
                borderColor = projected.color.copy(alpha = 0.55f),
                containerColor = projected.color.copy(alpha = 0.12f),
                contentPadding = 20.dp
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "PROJECTED END-TERM GRADE",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.7f)
                    )
                    Spacer(Modifier.height(10.dp))
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = projected.color.copy(alpha = 0.22f)
                    ) {
                        Text(
                            text = "${projected.grade}  •  ${projected.label}",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = projected.color,
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp)
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = projected.message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.88f),
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        if (showHinglishRoast) {
            Spacer(Modifier.height(14.dp))

            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 20.dp,
                contentPadding = 16.dp
            ) {
                Text(
                    text = "REMARKS",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "\"${projected.hinglishRoast}\"",
                    style = MaterialTheme.typography.bodyMedium,
                    fontStyle = FontStyle.Italic,
                    color = Color.White.copy(alpha = 0.92f)
                )
            }
        }

        Spacer(Modifier.height(24.dp))
        Button(
            onClick = onBackToSubjects,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
        ) {
            Text("Back to Subjects", fontWeight = FontWeight.SemiBold)
        }

        if (reviewItems.isNotEmpty()) {
            Spacer(Modifier.height(24.dp))
            Text(
                text = "ANSWER REVIEW",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(10.dp))
            reviewItems.forEach { item ->
                val statusColor = when {
                    item.isCorrect -> Color(0xFF22C55E)
                    item.selectedOption == null -> Color(0xFF94A3B8)
                    else -> Color(0xFFF87171)
                }
                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 5.dp),
                    cornerRadius = 16.dp,
                    borderColor = statusColor.copy(alpha = 0.45f),
                    contentPadding = 14.dp
                ) {
                    Text(
                        text = "Q${item.questionNumber}. ${item.prompt}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White
                    )
                    Spacer(Modifier.height(6.dp))
                    val yourAns = if (item.selectedOption != null) {
                        "${item.selectedOption}. ${item.selectedText.orEmpty()}"
                    } else {
                        "Not Answered"
                    }
                    Text(
                        text = "Your Answer: $yourAns",
                        style = MaterialTheme.typography.bodySmall,
                        color = statusColor
                    )
                    if (!item.isCorrect) {
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "Correct Answer: ${item.correctOption}. ${item.correctText}",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFF22C55E)
                        )
                    }
                    if (showExplanation && item.explanation.isNotBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Explanation: ${item.explanation}",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.72f)
                        )
                    }
                }
            }
        }
    }
}
