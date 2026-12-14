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
            year: unit.year ?? 2,
          }),
          createdAt: { timestampValue: nowIso },
        },
      },
    },
  ];
  for (const q of unit.questions) {
    const qId = `q${String(q.questionNumber).padStart(2, "0")}`;
    const opts = [
      { key: "A", text: q.optionA },
      { key: "B", text: q.optionB },
      { key: "C", text: q.optionC },
      { key: "D", text: q.optionD },
    ];
    const correctText = opts.find((o) => o.key === q.correctOption)?.text ?? q.optionA;
    for (let i = opts.length - 1; i > 0; i--) {
      const j = Math.floor(Math.random() * (i + 1));
      [opts[i], opts[j]] = [opts[j], opts[i]];
    }
    const letters = ["A", "B", "C", "D"];
    const newCorrect = letters[opts.findIndex((o) => o.text === correctText)] || "A";

    writes.push({
      update: {
        name: `${basePath}/subjects/${unit.subjectId}/questions/${qId}`,
        fields: toFirestoreFields({
          questionNumber: q.questionNumber,
          prompt: q.prompt,
          optionA: opts[0].text,
          optionB: opts[1].text,
          optionC: opts[2].text,
          optionD: opts[3].text,
          correctOption: newCorrect,
          explanation: q.explanation ?? "",
          difficulty: unit.difficulty,
        }),
      },
    });
  }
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
  console.log(`Published "${unit.name}" (${unit.questions.length} medium-hard MCQs, Year ${unit.year}).`);
}

async function main() {
  const token = getFirebaseAccessToken();
  const units = [
    ...JSON.parse(readFileSync("./cse202_units_1_3.json", "utf8")),
    ...JSON.parse(readFileSync("./cse202_units_4_6.json", "utf8")),
  ];
  for (const unit of units) {
    await publishUnit(token, unit);
  }
}

main().catch((err) => {
  console.error(err);
  process.exit(1);
});
