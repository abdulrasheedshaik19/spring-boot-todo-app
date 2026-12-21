const fs = require("fs");
const path = require("path");

try {
  const raw = fs.readFileSync(0, "utf8").trim();
  const payload = raw ? JSON.parse(raw) : {};
  const status = payload.status || "completed";
  const logPath = path.join(process.cwd(), ".cursor", "hooks", "audit.log");
  fs.appendFileSync(
    logPath,
    `${new Date().toISOString()} [stop] session_status=${status}\n`
  );
  process.stdout.write(JSON.stringify({}));
  process.exit(0);
} catch (_) {
  process.stdout.write(JSON.stringify({}));
  process.exit(0);
}
