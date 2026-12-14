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

async function commitWrites(token, writes) {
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
}

async function deleteSubject(token, subjectId) {
  const writes = [];
  const listRes = await fetch(
    `https://firestore.googleapis.com/v1/${basePath}/subjects/${subjectId}/questions?pageSize=200`,
    { headers: { Authorization: `Bearer ${token}` } }
  );
  if (listRes.ok) {
    const listJson = await listRes.json();
    for (const doc of listJson.documents ?? []) {
      writes.push({ delete: doc.name });
    }
  }
  writes.push({ delete: `${basePath}/subjects/${subjectId}` });
  await commitWrites(token, writes);
  console.log(`Deleted old subject "${subjectId}" (${writes.length - 1} questions).`);
}

async function publishUnit(token, unit) {
  const nowIso = new Date().toISOString();
  const writes = [
    {
      update: {
        name: `${basePath}/subjects/${unit.subjectId}`,
        fields: {
          ...toFirestoreFields({
            name: unit.name,
            description: unit.description,
            syllabusSummary: unit.syllabusSummary,
            difficulty: unit.difficulty,
            questionCount: unit.questions.length,
          }),
          createdAt: { timestampValue: nowIso },
        },
      },
    },
  ];
  for (const q of unit.questions) {
    const qId = `q${String(q.questionNumber).padStart(2, "0")}`;
    writes.push({
      update: {
        name: `${basePath}/subjects/${unit.subjectId}/questions/${qId}`,
        fields: toFirestoreFields({
          questionNumber: q.questionNumber,
          prompt: q.prompt,
          optionA: q.optionA,
          optionB: q.optionB,
          optionC: q.optionC,
          optionD: q.optionD,
          correctOption: q.correctOption,
          explanation: q.explanation ?? "",
          difficulty: unit.difficulty,
        }),
      },
    });
  }
  await commitWrites(token, writes);
  console.log(`Published "${unit.name}" (${unit.questions.length} easy MCQs).`);
}

async function main() {
  const token = getFirebaseAccessToken();
  await deleteSubject(token, "int335-4c73468f");

  const units = [
    ...JSON.parse(readFileSync("./int335_units_1_3.json", "utf8")),
    ...JSON.parse(readFileSync("./int335_units_4_6.json", "utf8")),
  ];
  for (const unit of units) {
    await publishUnit(token, unit);
  }
}

main().catch((err) => {
  console.error(err);
  process.exit(1);
});
