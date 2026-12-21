const fs = require("fs");
const path = require("path");

function appendAudit(entry) {
  try {
    const logPath = path.join(process.cwd(), ".cursor", "hooks", "audit.log");
    fs.appendFileSync(logPath, `${new Date().toISOString()} [afterFileEdit] ${entry}\n`);
  } catch (_) {
    // Ignore logging errors
  }
}

try {
  const raw = fs.readFileSync(0, "utf8").trim();
  const payload = raw ? JSON.parse(raw) : {};
  const filePath = payload.file_path || payload.path || "";

  if (filePath && fs.existsSync(filePath)) {
    const content = fs.readFileSync(filePath, "utf8");
    const secretPatterns = [
      { name: "GitHub Token", re: /\bghp_[A-Za-z0-9]{20,}\b/ },
      { name: "Atlassian/Confluence Token", re: /\bATATT[A-Za-z0-9_\-=]{20,}\b/ },
      { name: "AWS Access Key", re: /\bAKIA[0-9A-Z]{16}\b/ },
      { name: "Private Key Block", re: /-----BEGIN (RSA |EC |OPENSSH )?PRIVATE KEY-----/ }
    ];

    const hits = secretPatterns.filter((p) => p.re.test(content)).map((p) => p.name);
    if (hits.length > 0) {
      appendAudit(`SECRET_WARNING file=${filePath} matches=${hits.join(",")}`);
    } else {
      appendAudit(`CLEAN file=${filePath}`);
    }
  }

  process.stdout.write(JSON.stringify({}));
  process.exit(0);
} catch (err) {
  appendAudit(`ERROR ${err.message}`);
  process.stdout.write(JSON.stringify({}));
  process.exit(0);
}
