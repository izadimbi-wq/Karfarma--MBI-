const express = require("express");
const helmet = require("helmet");
const rateLimit = require("express-rate-limit");
const Database = require("better-sqlite3");
const crypto = require("node:crypto");

const app = express();
app.use(helmet());
app.use(express.json({ limit: "16kb" }));
app.use("/v1/", rateLimit({ windowMs: 60_000, limit: 30, standardHeaders: true, legacyHeaders: false }));

const db = new Database(process.env.LICENSE_DB || "licenses.sqlite");
db.pragma("journal_mode = WAL");
db.exec(`
CREATE TABLE IF NOT EXISTS devices (
  device_id TEXT PRIMARY KEY,
  trial_started_at INTEGER NOT NULL,
  trial_ends_at INTEGER NOT NULL,
  created_at INTEGER NOT NULL
);
CREATE TABLE IF NOT EXISTS licenses (
  code_hash TEXT PRIMARY KEY,
  plan TEXT NOT NULL CHECK(plan IN ('annual','perpetual')),
  duration_days INTEGER,
  device_id TEXT,
  activated_at INTEGER,
  expires_at INTEGER,
  revoked INTEGER NOT NULL DEFAULT 0,
  created_at INTEGER NOT NULL
);
CREATE TABLE IF NOT EXISTS activations (
  id INTEGER PRIMARY KEY AUTOINCREMENT,
  device_id TEXT NOT NULL,
  code_hash TEXT NOT NULL,
  activated_at INTEGER NOT NULL
);
`);

const now = () => Math.floor(Date.now() / 1000);
const hash = value => crypto.createHash("sha256").update(String(value)).digest("hex");
const validDevice = value => typeof value === "string" && /^[a-f0-9-]{16,80}$/i.test(value);
const sign = payload => {
  if (!process.env.LICENSE_PRIVATE_KEY) throw new Error("LICENSE_PRIVATE_KEY is not configured");
  const body = Buffer.from(JSON.stringify(payload)).toString("base64url");
  const signature = crypto.sign(null, Buffer.from(body), process.env.LICENSE_PRIVATE_KEY).toString("base64url");
  return { token: body + "." + signature, payload };
};

app.get("/health", (_req, res) => res.json({ ok: true, service: "karfarma-license" }));

app.post("/v1/trial/start", (req, res) => {
  const { deviceId } = req.body || {};
  if (!validDevice(deviceId)) return res.status(400).json({ error: "invalid_device_id" });
  const t = now();
  let row = db.prepare("SELECT * FROM devices WHERE device_id=?").get(deviceId);
  if (!row) {
    const start = t;
    db.prepare("INSERT INTO devices(device_id,trial_started_at,trial_ends_at,created_at) VALUES(?,?,?,?)")
      .run(deviceId, start, start + 30 * 86400, t);
    row = db.prepare("SELECT * FROM devices WHERE device_id=?").get(deviceId);
  }
  const license = db.prepare("SELECT * FROM licenses WHERE device_id=? AND revoked=0 ORDER BY activated_at DESC LIMIT 1").get(deviceId);
  const trialActive = t < row.trial_ends_at;
  const paidActive = !!license && (license.plan === "perpetual" || (license.expires_at && t < license.expires_at));
  const status = paidActive ? "licensed" : trialActive ? "trial" : "expired";
  const signed = sign({ product: "karfarma-mbi", deviceId, status, issuedAt: t,
    expiresAt: paidActive ? (license.plan === "perpetual" ? null : license.expires_at) : trialActive ? row.trial_ends_at : t,
    plan: paidActive ? license.plan : "trial" });
  res.json({ ...signed, trialStartedAt: row.trial_started_at, trialEndsAt: row.trial_ends_at });
});

app.post("/v1/license/activate", (req, res) => {
  const { deviceId, activationCode } = req.body || {};
  if (!validDevice(deviceId) || typeof activationCode !== "string" || activationCode.length < 8 || activationCode.length > 80)
    return res.status(400).json({ error: "invalid_request" });
  const codeHash = hash(activationCode.trim().toUpperCase());
  const license = db.prepare("SELECT * FROM licenses WHERE code_hash=?").get(codeHash);
  if (!license || license.revoked) return res.status(403).json({ error: "invalid_or_revoked_code" });
  if (license.device_id && license.device_id !== deviceId) return res.status(409).json({ error: "code_bound_to_another_device" });
  const t = now();
  if (license.activated_at && license.plan === "annual" && license.expires_at <= t)
    return res.status(403).json({ error: "license_expired" });
  const expiresAt = license.plan === "perpetual" ? null : (license.expires_at || t + license.duration_days * 86400);
  const tx = db.transaction(() => {
    db.prepare("UPDATE licenses SET device_id=?, activated_at=COALESCE(activated_at,?), expires_at=? WHERE code_hash=?")
      .run(deviceId, t, expiresAt, codeHash);
    db.prepare("INSERT INTO activations(device_id,code_hash,activated_at) VALUES(?,?,?)").run(deviceId, codeHash, t);
  });
  tx();
  const updated = db.prepare("SELECT * FROM licenses WHERE code_hash=?").get(codeHash);
  const signed = sign({ product: "karfarma-mbi", deviceId, status: "licensed", plan: updated.plan, issuedAt: t, expiresAt: updated.expires_at });
  res.json(signed);
});

app.post("/v1/license/status", (req, res) => {
  const { deviceId } = req.body || {};
  if (!validDevice(deviceId)) return res.status(400).json({ error: "invalid_device_id" });
  const t = now();
  const license = db.prepare("SELECT * FROM licenses WHERE device_id=? AND revoked=0 ORDER BY activated_at DESC LIMIT 1").get(deviceId);
  const device = db.prepare("SELECT * FROM devices WHERE device_id=?").get(deviceId);
  const paid = !!license && (license.plan === "perpetual" || (license.expires_at && t < license.expires_at));
  const trial = !!device && t < device.trial_ends_at;
  const status = paid ? "licensed" : trial ? "trial" : "expired";
  res.json(sign({ product: "karfarma-mbi", deviceId, status, plan: paid ? license.plan : "trial",
    issuedAt: t, expiresAt: paid ? license.expires_at : trial ? device.trial_ends_at : t }));
});

app.use((err, _req, res, _next) => {
  console.error(err);
  res.status(500).json({ error: "internal_error" });
});

const port = Number(process.env.PORT || 10000);
if (!process.env.LICENSE_PRIVATE_KEY) {
  console.error("LICENSE_PRIVATE_KEY is required; refusing to start without token signing.");
  process.exit(1);
}
const httpServer = app.listen(port, "0.0.0.0", () =>
  console.log("Karfarma MBI license service listening on " + port)
);
for (const signal of ["SIGTERM", "SIGINT"]) {
  process.on(signal, () => httpServer.close(() => {
    db.close();
    process.exit(0);
  }));
}
