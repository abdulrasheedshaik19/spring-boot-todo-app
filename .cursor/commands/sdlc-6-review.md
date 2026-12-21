# Step 6: Structured Code Review

Run the **Peer Code Reviewer** workflow for the specified User Story (e.g., `US-01`) using the `sdlc-code-review` skill.

1. Review `git diff` against `main` alongside `docs/stories/<US-ID>/requirements.md`.
2. Evaluate all 7 required checklist areas: Correctness, Security, Error Handling, Test Coverage, Code Clarity, DRY Principle, and Dependency Safety.
3. Write `docs/stories/<US-ID>/code-review.md` with findings and Pass/Warn/Fail verdicts.
4. Offer to fix any Critical/High issues immediately before Step 7.
