---
name: confluence-doc-sync
description: Fetches User Stories from Confluence via MCP and publishes PR summary overviews and generated documentation back to a Confluence space with secret redaction. Use in Step 1 (Requirements) and Step 8 (PR & Confluence Overview Sync).
disable-model-invocation: true
---

# Confluence Documentation Sync

## Prerequisites

- Confluence MCP configured in `.cursor/mcp.json` (gitignored; see `.cursor/mcp.json.example`).
- Target Confluence **Space Key** and optional parent page ID/title provided by the user.

## Reading a User Story (Step 1)

1. Check connected Confluence MCP tools (`search`, `get_page`, etc.).
2. If Confluence MCP is connected and the story page exists, fetch its title, description, acceptance criteria, and URL.
3. Otherwise, read `docs/user-stories/<US-ID>*.md` and record `Confluence Source: Local (docs/user-stories/)` in `requirements.md`.

## Publishing PR Summary Overview to Confluence (Step 8)

1. Write `docs/stories/<US-ID>/confluence-summary.md` using this overview template:

```markdown
# <US-ID>: <Story Title> — Delivery Overview

- **Repository**: `spring-boot-todo-app`
- **Branch**: `feat/<us-id>-<slug>`
- **Pull Request**: <PR URL>
- **Status**: Ready for Review / Merged

## Executive Summary
<2-3 sentences on what was built and why.>

## Key Changes
- <concise bulleted highlights of the story's code & generated docs only; do not mention `.cursor/` pipeline files>

## Verification & Test Summary
- **Tests**: <X passed, 0 failed>
- **Doc Quality Audit**: PASS (secrets excluded, `Not Found` edge cases verified, deterministic output)

## Known Limitations
- <any `Not Found` items or out-of-scope items>

## Artifacts
- Generated Documentation: `<path in repo>`
- SDLC Artifacts: `docs/stories/<US-ID>/`
```

2. Confirm zero secrets/tokens appear in `confluence-summary.md`.
3. Create or update the page `<US-ID>: <Story Title> — Delivery Overview` via Confluence MCP:
   - Space key: `springboot`
   - Parent page ID: `6389936` (the `spring-boot-todo-app` space homepage)
   - One child page per user story. Reuse the existing page if it already exists.
4. Record the Confluence page URL in `docs/stories/<US-ID>/status.md` and `docs/SDLC-TRACKER.md`.
5. If Confluence MCP is unavailable, keep `confluence-summary.md` committed locally and mark `Confluence Sync: Pending (MCP unavailable)` in `status.md`.
