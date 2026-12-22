# Run Agentic SDLC Pipeline for a User Story

Usage: `/sdlc-run US-01` (replace `US-01` with the story ID).

Act as the **`sdlc-orchestrator`** agent and run the full pipeline for the story in one pass.

## Startup

1. Check the current branch.
   - If it is already `feat/<us-id>-<slug>`, continue.
   - If it is `main` and the story branch does not exist, get the branch name for `<US-ID>` from `docs/SDLC-TRACKER.md`, then run `git checkout -b <branch>` from the latest `main`. Tell the user which branch was created.
   - Otherwise, stop and ask the user which branch to use.
2. Read `docs/stories/<US-ID>/status.md`. If it does not exist, create it from `docs/stories/_template/status.md`.
3. Resume from the first step not marked `APPROVED`. If a step's artifact already exists but is not approved, present it for approval instead of regenerating it.

## Phase Loop (Steps 1 to 8, in order)

For each step:

1. Run the specialist agent for that step (see the table in `sdlc-orchestrator.md`) and write its artifact under `docs/stories/<US-ID>/`.
2. Give a short summary of the artifact in chat (key points, not the full file).
3. **Ask for approval with the AskQuestion tool**, with options:
   - `Approve and continue to next step`
   - `Request changes` (the user describes the changes in the free-text "Other" answer)
4. If approved: mark the step `APPROVED` in `status.md` and move to the next step immediately. Do not ask about committing.
5. If changes are requested: log the feedback in `status.md`, increment the rework count, send the feedback to the **owning specialist agent**, regenerate the artifact, and ask for approval again.

Steps 2, 5, and 7 are automated: no approval question is needed unless their checks fail. If a check fails, follow the retry rules in `sdlc-orchestrator.md`.

## Finish

1. After Step 7 passes and Step 8 is approved, make one commit on `feat/<us-id>-<slug>` with all story artifacts, code, tests, and docs. Push the branch to `origin`. Never push to `main`.
2. Ask the user to open the PR on GitHub (`https://github.com/abdulrasheedshaik19/spring-boot-todo-app/pull/new/feat/<us-id>-<slug>`) and paste its link in chat.
3. When the link arrives, record it in `status.md` and `docs/SDLC-TRACKER.md`, then create the Confluence overview page as a child of space homepage `6389936` (space key `springboot`).
