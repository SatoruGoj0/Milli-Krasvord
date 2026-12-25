import fs from "node:fs";
import path from "node:path";
import { CATEGORIES } from "@/data/categories";
import { QUESTIONS } from "@/data/questions";
import { GENERATED_PUZZLES } from "@/data/puzzles.generated";

const outDir = path.join(process.cwd(), "android-native/app/src/main/assets");
fs.mkdirSync(outDir, { recursive: true });

fs.writeFileSync(
  path.join(outDir, "categories.json"),
  JSON.stringify(CATEGORIES, null, 0),
  "utf8"
);
fs.writeFileSync(
  path.join(outDir, "questions.json"),
  JSON.stringify(QUESTIONS, null, 0),
  "utf8"
);
fs.writeFileSync(
  path.join(outDir, "puzzles.json"),
  JSON.stringify(GENERATED_PUZZLES, null, 0),
  "utf8"
);

console.log(
  `Exported ${CATEGORIES.length} categories, ${QUESTIONS.length} questions, ${GENERATED_PUZZLES.length} puzzles -> ${outDir}`
);
