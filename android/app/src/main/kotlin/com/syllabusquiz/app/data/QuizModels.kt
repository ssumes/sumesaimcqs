package com.syllabusquiz.app.data

data class Subject(
    val id: String = "",
    val name: String = "",
    val description: String = "",
    val syllabusSummary: String = "",
    val difficulty: String = "medium",
    val questionCount: Int = 60,
    val year: Int = 1
)

data class Question(
    val id: String = "",
    val questionNumber: Int = 0,
    val prompt: String = "",
    val optionA: String = "",
    val optionB: String = "",
    val optionC: String = "",
    val optionD: String = "",
    val correctOption: String = "A",
    val explanation: String = "",
    val difficulty: String = "medium"
)

data class QuizAttempt(
    val id: String = "",
    val subjectId: String = "",
    val subjectName: String = "",
    val score: Int = 0,
    val totalQuestions: Int = 60,
    val completed: Boolean = false
)

data class AnswerReviewItem(
    val questionNumber: Int,
    val prompt: String,
    val selectedOption: String?,
    val selectedText: String?,
    val correctOption: String,
    val correctText: String,
    val isCorrect: Boolean,
    val explanation: String
)
