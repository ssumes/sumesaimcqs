import { readFileSync, existsSync } from "node:fs";
import { join } from "node:path";
import { homedir } from "node:os";

const PROJECT_ID = "sumesai-quiz-app";
const basePath = `projects/${PROJECT_ID}/databases/(default)/documents`;

function getFirebaseAccessToken() {
  const configPath = join(homedir(), ".config", "configstore", "firebase-tools.json");
  if (!existsSync(configPath)) {
    throw new Error(`Firebase CLI credentials not found at ${configPath}.`);
  }
  const config = JSON.parse(readFileSync(configPath, "utf8"));
  const token = config?.tokens?.access_token;
  if (!token) throw new Error("No access_token found in firebase-tools.json.");
  return token;
}

function toFirestoreValue(val) {
  if (typeof val === "number" && Number.isInteger(val)) return { integerValue: String(val) };
  if (typeof val === "boolean") return { booleanValue: val };
  return { stringValue: String(val ?? "") };
}

function toFirestoreFields(obj) {
  const fields = {};
  for (const [k, v] of Object.entries(obj)) fields[k] = toFirestoreValue(v);
  return fields;
}

async function main() {
  const token = getFirebaseAccessToken();
  const units = [
    ...JSON.parse(readFileSync("./int335_units_1_3.json", "utf8")),
    ...JSON.parse(readFileSync("./int335_units_4_6.json", "utf8")),
  ];

  // Pick 7 from units 1-4 and 6 from units 5-6 (total = 40), interleaved across all units
  const counts = [7, 7, 7, 7, 6, 6];
  const buckets = units.map((unit, idx) => unit.questions.slice(0, counts[idx]));
  const mixed = [];
  for (let round = 0; round < 7; round++) {
    for (let u = 0; u < buckets.length; u++) {
      if (buckets[u][round]) mixed.push(buckets[u][round]);
    }
  }

  const subjectId = "int335-mixed-40";
  const nowIso = new Date().toISOString();
  const writes = [
    {
      update: {
        name: `${basePath}/subjects/${subjectId}`,
        fields: {
          ...toFirestoreFields({
            name: "int335 - Full Syllabus Mixed Test (All 6 Units)",
            description: "40 easy-level MCQs mixed across Units 1 to 6",
            syllabusSummary: "Mixed practice test covering all 6 units of Foundations of Learning, Creativity and Design Thinking.",
            difficulty: "easy",
            questionCount: mixed.length,
          }),
          createdAt: { timestampValue: nowIso },
        },
      },
    },
  ];

  mixed.forEach((q, idx) => {
    const num = idx + 1;
    const qId = `q${String(num).padStart(2, "0")}`;
    writes.push({
      update: {
        name: `${basePath}/subjects/${subjectId}/questions/${qId}`,
        fields: toFirestoreFields({
          questionNumber: num,
          prompt: q.prompt,
          optionA: q.optionA,
          optionB: q.optionB,
          optionC: q.optionC,
          optionD: q.optionD,
          correctOption: q.correctOption,
          explanation: q.explanation ?? "",
          difficulty: "easy",
        }),
      },
    });
  });

  const res = await fetch(`https://firestore.googleapis.com/v1/${basePath}:commit`, {
    method: "POST",
    headers: {
      Authorization: `Bearer ${token}`,
      "Content-Type": "application/json",
    },
    body: JSON.stringify({ writes }),
  });

  if (!res.ok) {
    throw new Error(`Firestore commit failed (${res.status}): ${await res.text()}`);
  }

  console.log(`Published "${subjectId}" (${mixed.length} mixed easy MCQs across all 6 units).`);
}

main().catch((err) => {
  console.error(err);
  process.exit(1);
});
