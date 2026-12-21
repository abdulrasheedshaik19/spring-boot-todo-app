const fs = require("fs");
const path = require("path");

function readStdin() {
  return fs.readFileSync(0, "utf8");
}

function appendAudit(entry) {
  try {
    const logPath = path.join(process.cwd(), ".cursor", "hooks", "audit.log");
    fs.appendFileSync(logPath, `${new Date().toISOString()} [beforeShellExecution] ${entry}\n`);
  } catch (_) {
    // Ignore logging errors
  }
}

try {
  const raw = readStdin().trim();
  const payload = raw ? JSON.parse(raw) : {};
  const cmd = String(payload.command || "");

  const blockedPatterns = [
    { re: /git\s+push\s+.*(--force|-f)\b/i, reason: "Force-pushing is blocked by SDLC policy." },
    { re: /git\s+reset\s+--hard/i, reason: "Hard git reset is blocked by SDLC policy." },
    { re: /\brm\s+-rf\s+[\/\\]/i, reason: "Destructive root deletion is blocked." },
    { re: /(ghp_[A-Za-z0-9]{20,}|ATATT[A-Za-z0-9_\-=]{20,}|AKIA[0-9A-Z]{16})/, reason: "Potential secret/token detected in shell command." }
  ];

  for (const rule of blockedPatterns) {
    if (rule.re.test(cmd)) {
      appendAudit(`DENY: ${rule.reason} | cmd=${cmd.slice(0, 120)}`);
      process.stdout.write(
        JSON.stringify({
          permission: "deny",
          user_message: `Blocked by SDLC hook: ${rule.reason}`,
          agent_message: `SDLC guard-shell hook denied this command: ${rule.reason}`
        })
      );
      process.exit(0);
    }
  }

  appendAudit(`ALLOW: ${cmd.slice(0, 120)}`);
  process.stdout.write(JSON.stringify({ permission: "allow" }));
  process.exit(0);
} catch (err) {
  process.stdout.write(
    JSON.stringify({
      permission: "deny",
      user_message: `guard-shell hook error: ${err.message}`,
      agent_message: `guard-shell hook failed safely: ${err.message}`
    })
  );
  process.exit(0);
}
