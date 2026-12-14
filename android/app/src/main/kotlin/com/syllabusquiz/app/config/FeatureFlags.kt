package com.syllabusquiz.app.config

import com.google.firebase.remoteconfig.FirebaseRemoteConfig

data class FeatureFlags(
    val requireLogin: Boolean = false,
    val enableNegativeMarkingPrompt: Boolean = true,
    val showProjectedGrade: Boolean = true,
    val showHinglishRoast: Boolean = true,
    val showAttemptsTab: Boolean = true,
    val showExplanation: Boolean = true,
    val showWatermark: Boolean = true,
    val latestVersionCode: Long = 2L,
    val latestVersionName: String = "1.1.0",
    val updateApkUrl: String = "",
    val updateNotes: String = "",
    val forceUpdate: Boolean = false,
    val announcementText: String = "",
    val announcementPublishedAtMs: Long = 0L
) {
    companion object {
        fun fromRemoteConfig(rc: FirebaseRemoteConfig): FeatureFlags = FeatureFlags(
            requireLogin = rc.getBoolean("require_login"),
            enableNegativeMarkingPrompt = rc.getBoolean("enable_negative_marking_prompt"),
            showProjectedGrade = rc.getBoolean("show_projected_grade"),
            showHinglishRoast = rc.getBoolean("show_hinglish_roast"),
            showAttemptsTab = rc.getBoolean("show_attempts_tab"),
            showExplanation = rc.getBoolean("show_explanation"),
            showWatermark = rc.getBoolean("show_watermark"),
            latestVersionCode = rc.getLong("latest_version_code"),
            latestVersionName = rc.getString("latest_version_name"),
            updateApkUrl = rc.getString("update_apk_url"),
            updateNotes = rc.getString("update_notes"),
            forceUpdate = rc.getBoolean("force_update"),
            announcementText = rc.getString("announcement_text"),
            announcementPublishedAtMs = rc.getLong("announcement_published_at_ms")
        )
    }
}
