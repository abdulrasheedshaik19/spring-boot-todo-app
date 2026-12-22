# Agentic SDLC Master Tracker (`spring-boot-todo-app`)

Tracks all 5 lean Automated Documentation Sync user stories, their dedicated feature branches, Pull Requests, and Confluence overview pages.

| Story ID | Title | Branch | Current Step | HITL Status | PR Link | Confluence Overview |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `US-01` | Automated API Endpoint & Domain Model Doc Sync | `feat/us-01-api-model-doc-sync` | Step 8: PR & Confluence | Approved (Awaiting PR) | — | — |
| `US-02` | Automated Maven Dependency & Security Inventory Sync | `feat/us-02-dependency-doc-sync` | Not Started | Pending | — | — |
| `US-03` | Automated Runtime Config Doc Sync (Secret Redaction) | `feat/us-03-config-doc-sync` | Not Started | Pending | — | — |
| `US-04` | Automated Architecture & Component Diagram Sync | `feat/us-04-arch-diagram-sync` | Not Started | Pending | — | — |
| `US-05` | Automated Documentation Drift Verification Gate | `feat/us-05-doc-drift-checker` | Not Started | Pending | — | — |

## Folder Convention
- **Inputs**: `docs/user-stories/US-XX-*.md`
- **Per-Story SDLC Outputs**: `docs/stories/US-XX/` (`status.md`, `requirements.md`, `architecture.md`, `design-review.md`, `impl-plan.md`, `code-review.md`, `verification-report.md`, `pr-description.md`, `confluence-summary.md`)
- **Synced Documentation Outputs**: `docs/generated/*.md`
