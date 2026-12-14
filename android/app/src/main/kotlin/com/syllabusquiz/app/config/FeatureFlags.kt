package com.syllabusquiz.app.config

import com.google.firebase.remoteconfig.FirebaseRemoteConfig

data class FeatureFlags(
    val requireLogin: Boolean = false,
    val enableNegativeMarkingPrompt: Boolean = true,
    val showProjectedGrade: Boolean = true,
    val showHinglishRoast: Boolean = true,
    val showAttemptsTab: Boolean = true,
    val showExplanation: Boolean = true,
    val showWatermark: Boolean = true
) {
    companion object {
        fun fromRemoteConfig(rc: FirebaseRemoteConfig): FeatureFlags = FeatureFlags(
            requireLogin = rc.getBoolean("require_login"),
            enableNegativeMarkingPrompt = rc.getBoolean("enable_negative_marking_prompt"),
            showProjectedGrade = rc.getBoolean("show_projected_grade"),
            showHinglishRoast = rc.getBoolean("show_hinglish_roast"),
            showAttemptsTab = rc.getBoolean("show_attempts_tab"),
            showExplanation = rc.getBoolean("show_explanation"),
            showWatermark = rc.getBoolean("show_watermark")
        )
    }
}
