# Step 7: Verification Suite

Run the **Verification** workflow for the specified User Story (e.g., `US-01`) using the `doc-quality-verifier` skill.

1. Execute the full unit + integration test suite and capture exact command output.
2. Execute the Automated Documentation Sync generator on `spring-boot-todo-app/` and validate the output document's content quality (completeness, accuracy vs code, `Not Found` handling, secret redaction, determinism).
3. Write `docs/stories/<US-ID>/verification-report.md` with complete evidence.
