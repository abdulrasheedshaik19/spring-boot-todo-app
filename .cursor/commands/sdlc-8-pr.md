# Step 8: Pull Request & Confluence Overview Sync

Run the **`pr-author`** workflow for the specified User Story (e.g., `US-01`) using the `sdlc-pr-generator` and `confluence-doc-sync` skills.

1. Update `CHANGELOG.md` with the story entry.
2. Generate `docs/stories/<US-ID>/pr-description.md` containing all 5 mandatory sections: Summary, Changes Made, Test Evidence, Known Limitations, and Reviewer Checklist.
3. Commit remaining changes, push `feat/<us-id>-<slug>` to `origin`, and open the GitHub Pull Request (1 PR per User Story).
4. Generate `docs/stories/<US-ID>/confluence-summary.md` (PR overview for Confluence) and publish/update it in your Confluence space via MCP.
5. Update `docs/stories/<US-ID>/status.md` and `docs/SDLC-TRACKER.md` with the PR link and Confluence page link.
