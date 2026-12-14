# sumesaimcqs

**sumesaimcqs** is an Android MCQ quiz and exam-preparation app built with **Kotlin**, **Jetpack Compose**, and **Firebase** (Authentication, Cloud Firestore, and Remote Config) on the 100% free Spark plan.

It turns any course syllabus into an interactive **60-question MCQ practice test** stored in the cloud so students can practice anytime, simulate real exam marking, and see where they stand before their end-term exams.

---

## Download
- **Latest APK (`v1.5.0`)**: [Download sumesaimcqs-v1.5.0.apk](https://github.com/ssumes/sumesaimcqs/releases/download/v1.5.0/sumesaimcqs-v1.5.0.apk)
- **Releases Page**: [github.com/ssumes/sumesaimcqs/releases](https://github.com/ssumes/sumesaimcqs/releases)

---

## What It Is Used For
- **Syllabus-Driven Exam Practice**: Practice 60 targeted MCQs per subject covering every unit and subtopic of your university syllabus.
- **Negative Marking Simulation**: Test yourself under real exam pressure with an optional **`-0.25` negative marking** mode (`+1` for correct, `-0.25` for wrong) or standard `+1 / 0` mode.
- **Instant Concept Revision**: View immediate answer feedback and concise explanations after each question so you learn as you practice.
- **End-Term Readiness Check**: Get a **Projected End-Term Grade** (`O`, `A+`, `A`, `B+`, `B`, `C`, `F`) based on your net accuracy—plus a witty Hinglish reality check to keep revision fun.
- **Live Cloud Updates Without Reinstalling**: New subjects, updated question sets, and feature toggles (`require_login`, negative marking prompt, grade projection, explanations, etc.) update remotely from Firebase without needing to reinstall the app.

---

## Key Features
- **2-Second `sumes` Opening Intro**: Smooth fade-in and fade-out splash animation.
- **Dark Glassmorphic UI**: Translucent bordered glass cards, ambient glow backdrop, and a subtle `made by sumes` bottom watermark.
- **Flexible Access**: Works seamlessly in guest mode or with Firebase Email/Password sign-in (controlled remotely via `require_login`).
- **Automated Syllabus-to-MCQ Publisher**: Includes scripts in `automation/` to generate and publish 60-MCQ quizzes from any syllabus directly to Cloud Firestore.

---

## Tech Stack
- **Android**: Kotlin, Jetpack Compose, Material 3
- **Backend (Free Spark Plan)**: Cloud Firestore, Firebase Authentication, Firebase Remote Config
- **Automation**: Node.js, Firebase REST / Admin SDK, Gemini API
