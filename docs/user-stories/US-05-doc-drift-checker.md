# US-05: Documentation Drift Check

## User Story
**As a** PR reviewer,
**I want** a check that fails when the generated docs no longer match the code,
**So that** stale documentation cannot be merged.

## Acceptance Criteria
1. Running the check regenerates the docs in a temporary folder and compares them with the committed `docs/generated/*.md` files.
2. The check exits with code `0` when everything matches, and exits non-zero and names the stale or missing file when it does not.
