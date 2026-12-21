---
name: doc-quality-verifier
description: Verifies generated Automated Documentation Sync Markdown files for completeness, accuracy against source code, Not Found handling, secret redaction, and determinism. Use in Step 7 (Verify) alongside unit and integration tests.
disable-model-invocation: true
---

# Documentation Quality Verifier

Run this content-quality check after executing unit and integration tests in Step 7.

## Verification Checks

1. **Completeness**: Confirm all required sections defined in `requirements.md` are present and non-empty.
2. **Source Accuracy**: Cross-check generated endpoints, entities, properties, or dependencies against actual files in `spring-boot-todo-app/`.
3. **Edge-Case (`Not Found`) Check**: Run the generator on an empty directory and a partial fixture; confirm missing fields render as `Not Found` without crashing.
4. **Secret Redaction Check**: Search generated output for `password`, `secret`, `token`, `api_key`, `Bearer `, `-----BEGIN` — confirm sensitive values are `[REDACTED]` or excluded.
5. **Determinism Check**: Run the generator twice on the same input and confirm `git diff` / byte comparison is identical.

## Output Template (`docs/stories/<US-ID>/verification-report.md`)

```markdown
# Verification Report — <US-ID>

## 1. Automated Test Suite Results
- **Command**: `<exact command>`
- **Result**: PASS / FAIL (`X` passed, `Y` failed)
- **Output**:
\`\`\`
<paste actual test runner output>
\`\`\`

## 2. Documentation Content Quality Audit
| Check | Status | Evidence |
| :--- | :--- | :--- |
| Required sections present | PASS/FAIL | ... |
| Matches live source code | PASS/FAIL | ... |
| Empty repo / missing-field `Not Found` handling | PASS/FAIL | ... |
| Secret exclusion / redaction | PASS/FAIL | ... |
| Deterministic re-run (zero diff) | PASS/FAIL | ... |
```
