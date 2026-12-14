import { readFileSync, existsSync } from "node:fs";
import { join } from "node:path";
import { homedir } from "node:os";
import { randomUUID } from "node:crypto";

const PROJECT_ID = "sumesai-quiz-app";

function getFirebaseAccessToken() {
  const configPath = join(homedir(), ".config", "configstore", "firebase-tools.json");
  if (!existsSync(configPath)) {
    throw new Error(
      `Firebase CLI credentials not found at ${configPath}. Run "npx -y firebase-tools@latest login" first.`
    );
  }
  const config = JSON.parse(readFileSync(configPath, "utf8"));
  const token = config?.tokens?.access_token;
  if (!token) {
    throw new Error("No access_token found in firebase-tools.json.");
  }
  return token;
}

function toFirestoreValue(val) {
  if (typeof val === "number" && Number.isInteger(val)) {
    return { integerValue: String(val) };
  }
  if (typeof val === "boolean") {
    return { booleanValue: val };
  }
  return { stringValue: String(val ?? "") };
}

function toFirestoreFields(obj) {
  const fields = {};
  for (const [k, v] of Object.entries(obj)) {
    fields[k] = toFirestoreValue(v);
  }
  return fields;
}

async function publishQuizJson(jsonPath, existingSubjectId) {
  const quiz = JSON.parse(readFileSync(jsonPath, "utf8"));
  if (!quiz?.name || !Array.isArray(quiz.questions) || quiz.questions.length === 0) {
    throw new Error("Invalid quiz JSON: must contain name and non-empty questions array.");
  }

  const token = getFirebaseAccessToken();
  const basePath = `projects/${PROJECT_ID}/databases/(default)/documents`;
  const subjectId = existingSubjectId || (quiz.name.toLowerCase().replace(/[^a-z0-9_-]/g, "-") + "-" + randomUUID().slice(0, 8));
  const nowIso = new Date().toISOString();

  const writes = [
    {
      update: {
        name: `${basePath}/subjects/${subjectId}`,
        fields: {
          ...toFirestoreFields({
            name: quiz.name,
            description: quiz.description ?? "",
            syllabusSummary: quiz.syllabusSummary ?? "",
            difficulty: quiz.difficulty ?? "medium",
            questionCount: quiz.questions.length,
          }),
          createdAt: { timestampValue: nowIso },
        },
      },
    },
  ];

  const keptNames = new Set();
  for (const q of quiz.questions) {
    const qId = `q${String(q.questionNumber).padStart(2, "0")}`;
    const docName = `${basePath}/subjects/${subjectId}/questions/${qId}`;
    keptNames.add(docName);
    writes.push({
      update: {
        name: docName,
        fields: toFirestoreFields({
          questionNumber: q.questionNumber,
          prompt: q.prompt,
          optionA: q.optionA,
          optionB: q.optionB,
          optionC: q.optionC,
          optionD: q.optionD,
          correctOption: q.correctOption,
          explanation: q.explanation ?? "",
          difficulty: quiz.difficulty ?? "medium",
        }),
      },
    });
  }

  if (existingSubjectId) {
    const listRes = await fetch(
      `https://firestore.googleapis.com/v1/${basePath}/subjects/${subjectId}/questions?pageSize=200`,
      { headers: { Authorization: `Bearer ${token}` } }
    );
    if (listRes.ok) {
      const listJson = await listRes.json();
      for (const doc of listJson.documents ?? []) {
        if (!keptNames.has(doc.name)) {
          writes.push({ delete: doc.name });
        }
      }
    }
  }

  const res = await fetch(
    `https://firestore.googleapis.com/v1/${basePath}:commit`,
    {
      method: "POST",
      headers: {
        Authorization: `Bearer ${token}`,
        "Content-Type": "application/json",
      },
      body: JSON.stringify({ writes }),
    }
  );

  if (!res.ok) {
    const text = await res.text();
    throw new Error(`Firestore commit failed (${res.status}): ${text}`);
  }

  console.log(
    `Published "${quiz.name}" (${quiz.questions.length} MCQs) to Firestore in ${PROJECT_ID} (subjectId=${subjectId}).`
  );
}

const fileArg = process.argv[2];
const subjectIdArg = process.argv[3];
if (!fileArg) {
  console.error("Usage: node publish_quiz.mjs <path-to-quiz.json> [existing-subject-id]");
  process.exit(1);
}

publishQuizJson(fileArg, subjectIdArg).catch((err) => {
  console.error(err);
  process.exit(1);
});
