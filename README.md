# sumesaimcqs

An Android quiz app powered by **Firebase Authentication**, **Cloud Firestore**, and **Firebase Remote Config** — built on the free Spark plan.

## Download APK
- Direct APK in repo: [releases/sumesaimcqs-v1.0.0.apk](releases/sumesaimcqs-v1.0.0.apk)

## Features
- **2-second `sumes` opening intro** with fade-in/fade-out
- **Dark glassmorphic UI** with a subtle `made by sumes` bottom watermark
- **Optional `-0.25` negative marking** prompt before starting each test
- **Result screen** with net score breakdown, **Projected End-Term Grade**, and **Hinglish Reality Check**
- **Remote Config feature toggles** (`require_login`, `enable_negative_marking_prompt`, `show_projected_grade`, `show_hinglish_roast`, `show_attempts_tab`, `show_explanation`, `show_watermark`)
- **Automated 60-MCQ syllabus publisher** in `automation/`
