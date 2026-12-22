---
name: sdlc-pr-generator
description: Generates the 5-section capstone Pull Request description, updates CHANGELOG.md, and creates the GitHub Pull Request. Use in Step 8 (PR Using Agentic SDLC).
disable-model-invocation: true
---

# SDLC Pull Request Generator

## Workflow

1. Confirm current branch is `feat/<us-id>-<slug>` (never `main`) and Step 7 verification passed.
2. Add an entry to `CHANGELOG.md` under `## [Unreleased]`.
3. Write `docs/stories/<US-ID>/pr-description.md` with **all 5 mandatory sections**. Only list files that belong to the story (its source code, tests, `docs/generated/`, `docs/stories/<US-ID>/`, and its `CHANGELOG.md` entry). Do not list or describe `.cursor/` pipeline files (agents, commands, rules, skills, hooks) or other setup files:

```markdown
## Summary
<2–3 sentence overview of what was built and why.>

## Changes Made
- `<file-path>` — <reason for adding/modifying>

## Test Evidence
\`\`\`
<paste actual test run output from Step 7 or link to CI results>
\`\`\`

## Known Limitations
- <items marked 'Not Found', out-of-scope features, or known constraints>

## Reviewer Checklist
- [ ] Functional & non-functional requirements in `requirements.md` are satisfied
- [ ] Architecture and design review decisions in `architecture.md` / `design-review.md` are followed
- [ ] No secrets or credentials are exposed in code or generated docs
- [ ] Unit, integration, and `Not Found` edge-case tests pass
- [ ] Generated documentation is accurate and synced (local + Confluence if configured)
- [ ] `CHANGELOG.md` is updated
```

4. Push the branch (`git push -u origin <branch>`) and open the PR via `gh pr create --title "<US-ID>: <title>" --body-file docs/stories/<US-ID>/pr-description.md` (if `gh` is not installed, provide the direct GitHub compare URL so the user can open the PR in one click).
