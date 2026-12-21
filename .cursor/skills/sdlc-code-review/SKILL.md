---
name: sdlc-code-review
description: Performs the structured 7-area capstone peer code review covering Correctness, Security, Error Handling, Test Coverage, Code Clarity, DRY Principle, and Dependency Safety. Use in Step 6 (Review) before verification and PR creation.
disable-model-invocation: true
---

# SDLC 7-Area Code Review

Evaluate the branch diff against `docs/stories/<US-ID>/requirements.md` across all 7 required areas.

## Mandatory Checklist

| Review Area | Evaluation Question |
| :--- | :--- |
| **Correctness** | Does each component behave as specified in `requirements.md`? |
| **Security** | Are secrets excluded from output? Is user input validated? |
| **Error Handling** | Are all API failures, missing files, and empty repos handled gracefully? |
| **Test Coverage** | Do tests cover the happy path AND the `Not Found` / missing-field edge cases? |
| **Code Clarity** | Are function names self-explanatory? Is logic easy to follow without comments? |
| **DRY Principle** | Is there duplicated logic that should be refactored into a shared function? |
| **Dependency Safety** | Are any new or existing dependencies known-vulnerable or outdated? |

## Output Template (`docs/stories/<US-ID>/code-review.md`)

```markdown
# Code Review — <US-ID>

## Summary
- **Branch**: `<branch>`
- **Overall Verdict**: PASS / PASS WITH WARNINGS / CHANGES REQUESTED

## 7-Area Checklist Results

| Area | Status | Notes / Citations |
| :--- | :--- | :--- |
| Correctness | PASS/WARN/FAIL | ... |
| Security | PASS/WARN/FAIL | ... |
| Error Handling | PASS/WARN/FAIL | ... |
| Test Coverage | PASS/WARN/FAIL | ... |
| Code Clarity | PASS/WARN/FAIL | ... |
| DRY Principle | PASS/WARN/FAIL | ... |
| Dependency Safety | PASS/WARN/FAIL | ... |

## Detailed Findings
- **Critical**: ...
- **Suggestion**: ...
- **Nice to Have**: ...
```
