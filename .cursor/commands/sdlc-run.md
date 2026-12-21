# Run Full Agentic SDLC Pipeline (Orchestrated)

Act as the **`sdlc-orchestrator`** agent for the specified User Story (e.g., `/sdlc-run US-01`).

1. Ensure feature branch `feat/<us-id>-<slug>` exists and initialize `docs/stories/<US-ID>/status.md` from `docs/stories/_template/status.md`.
2. Run Steps 1 through 8 sequentially by delegating each step to its specialist agent:
   - Step 1: `requirements-analyst` → `requirements.md` (**HITL Gate**)
   - Step 2: `system-architect` → `architecture.md`
   - Step 3: `design-reviewer` → `design-review.md` + updated `architecture.md` (**HITL Gate**)
   - Step 4: `implementation-planner` → `impl-plan.md` (**HITL Gate**)
   - Step 5: `implementer` → code + tests + generated docs
   - Step 6: `code-reviewer` → `code-review.md` (**HITL Gate if issues**)
   - Step 7: `verifier` → `verification-report.md`
   - Step 8: `pr-author` → `CHANGELOG.md`, `pr-description.md`, GitHub PR, and `confluence-summary.md` synced to Confluence (**HITL Gate**)
3. If the human rejects or requests changes at any gate, log the feedback in `status.md` and route rework strictly back to that step's specialist agent before advancing.
4. Update `docs/stories/<US-ID>/status.md` and `docs/SDLC-TRACKER.md` after every step.
