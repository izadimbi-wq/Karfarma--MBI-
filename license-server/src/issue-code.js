const Database = require("better-sqlite3");
const crypto = require("node:crypto");
const db = new Database(process.env.LICENSE_DB || "licenses.sqlite");
const plan = process.argv[2];
if (!["annual", "perpetual"].includes(plan)) {
  console.error("Usage: npm run issue -- annual|perpetual");
  process.exit(1);
}
const code = "MBI-" + crypto.randomBytes(10).toString("hex").toUpperCase().match(/.{1,5}/g).join("-");
const durationDays = plan === "annual" ? 365 : null;
const codeHash = crypto.createHash("sha256").update(code).digest("hex");
db.prepare("INSERT INTO licenses(code_hash,plan,duration_days,created_at) VALUES(?,?,?,?)")
  .run(codeHash, plan, durationDays, Math.floor(Date.now()/1000));
console.log(code);
