# Step 1: Requirements Gathering

Run the **Requirements Analyst** workflow for the specified User Story (e.g., `US-01`).

1. Read the User Story from Confluence (using the `confluence-doc-sync` skill if Confluence MCP is available) or from `docs/user-stories/<US-ID>*.md`.
2. Inspect relevant files in `spring-boot-todo-app/` to ground your understanding.
3. Ask 3–5 concise clarifying questions to the user and **wait for their answers**.
4. Once answered, write `docs/stories/<US-ID>/requirements.md` covering Functional Requirements, Non-Functional Requirements, Acceptance Criteria, Clarifying Q&A, and Out of Scope.
5. Stage and commit `docs/stories/<US-ID>/requirements.md` on feature branch `feat/<us-id>-<slug>` after user confirmation.
