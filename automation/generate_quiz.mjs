import { readFileSync } from "node:fs";
import { initializeApp, applicationDefault } from "firebase-admin/app";
import { getFirestore, FieldValue } from "firebase-admin/firestore";

/**
 * Free-tier (Spark plan) syllabus-to-60-MCQ publisher for sumesai.
 *
 * Usage:
 *   $env:GEMINI_API_KEY="your-free-google-ai-studio-key"
 *   $env:GOOGLE_APPLICATION_CREDENTIALS="path/to/service-account.json"
 *   node generate_quiz.mjs --subject "Operating Systems" --syllabus ./syllabus.txt
 */
function parseArgs(argv) {
  const args = {};
  for (let i = 2; i < argv.length; i++) {
    if (argv[i] === "--subject" && argv[i + 1]) args.subject = argv[++i];
    else if (argv[i] === "--syllabus" && argv[i + 1]) args.syllabusPath = argv[++i];
    else if (argv[i] === "--text" && argv[i + 1]) args.syllabusText = argv[++i];
  }
  return args;
}

async function generateQuestionsWithGemini(subjectName, syllabusText) {
  const apiKey = process.env.GEMINI_API_KEY;
  if (!apiKey) {
    throw new Error("Missing GEMINI_API_KEY environment variable.");
  }

  const prompt = `Act as an experienced university professor and exam paper setter. Analyse the complete syllabus and PYQs. Identify repeated questions, important topics, and exam patterns. Generate the most expected 60 medium-difficulty MCQs covering every topic and subtopic for the subject "${subjectName}". Include tricky, conceptual, and application-based questions with four options, correct answers, and explanations. Think like a professor preparing the actual exam. Don't skip any topic.

Syllabus:
${syllabusText}

Return ONLY valid JSON matching this schema:
{
  "description": "Short 1-sentence description of the subject",
  "syllabusSummary": "Concise 2-sentence summary of covered topics",
  "questions": [
    {
      "questionNumber": 1,
      "prompt": "Question text",
      "optionA": "Option A text",
      "optionB": "Option B text",
      "optionC": "Option C text",
      "optionD": "Option D text",
      "correctOption": "A",
      "explanation": "Brief explanation of why the answer is correct"
    }
  ]
}
Ensure there are exactly 60 questions numbered 1 to 60, and correctOption is one of "A", "B", "C", or "D".`;

  const response = await fetch(
    `https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent?key=${apiKey}`,
    {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({
        contents: [{ parts: [{ text: prompt }] }],
        generationConfig: {
          responseMimeType: "application/json",
        },
      }),
    }
  );

  if (!response.ok) {
    const errText = await response.text();
    throw new Error(`Gemini API error (${response.status}): ${errText}`);
  }

  const payload = await response.json();
  const rawText = payload?.candidates?.[0]?.content?.parts?.[0]?.text;
  if (!rawText) {
    throw new Error("Empty response from Gemini API.");
  }
  return JSON.parse(rawText);
}

async function main() {
  const { subject, syllabusPath, syllabusText } = parseArgs(process.argv);
  if (!subject || (!syllabusPath && !syllabusText)) {
    console.error(
      'Usage: node generate_quiz.mjs --subject "<Subject Name>" --syllabus <path-to-syllabus.txt>'
    );
    process.exit(1);
  }

  const syllabus = syllabusText ?? readFileSync(syllabusPath, "utf8");
  console.log(`Generating 60 medium-level MCQs for "${subject}"...`);
  const generated = await generateQuestionsWithGemini(subject, syllabus);

  if (!Array.isArray(generated.questions) || generated.questions.length !== 60) {
    throw new Error(
      `Expected 60 questions, got ${generated.questions?.length ?? 0}.`
    );
  }

  initializeApp({
    credential: applicationDefault(),
    projectId: "sumesai-quiz-app",
  });
  const db = getFirestore();

  const subjectRef = db.collection("subjects").doc();
  const batch = db.batch();

  batch.set(subjectRef, {
    name: subject,
    description: generated.description ?? `60 medium-level MCQs for ${subject}`,
    syllabusSummary: generated.syllabusSummary ?? syllabus.slice(0, 300),
    difficulty: "medium",
    questionCount: 60,
    createdAt: FieldValue.serverTimestamp(),
  });

  generated.questions.forEach((q, idx) => {
    const qRef = subjectRef.collection("questions").doc();
    batch.set(qRef, {
      questionNumber: q.questionNumber ?? idx + 1,
      prompt: q.prompt,
      optionA: q.optionA,
      optionB: q.optionB,
      optionC: q.optionC,
      optionD: q.optionD,
      correctOption: String(q.correctOption).trim().toUpperCase().slice(0, 1),
      explanation: q.explanation ?? "",
      difficulty: "medium",
    });
  });

  await batch.commit();
  console.log(
    `Published "${subject}" (60 MCQs) to Firestore in sumesai-quiz-app (subjectId=${subjectRef.id}).`
  );
}

main().catch((err) => {
  console.error(err);
  process.exit(1);
});
