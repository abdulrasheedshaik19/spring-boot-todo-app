# Code Review — US-01

## Summary

- **Branch**: `feat/us-01-api-model-doc-sync`
- **Overall Verdict**: PASS WITH WARNINGS
- **Blocking issues**: None. Step 7 can proceed.
- **Scope**: 5 generator classes, 4 test classes, and `docs/generated/api-and-model.md`. The uncommitted `.cursor/` changes are pipeline files and were not reviewed.
- **Evidence**: The existing Surefire reports show 62 tests run, 0 failures, 0 errors. This review did not re-run Maven; that belongs to Step 7. The compiled generator was run against the real source into a temporary file, and its output matched `docs/generated/api-and-model.md`.

Files are in `spring-boot-todo-app/src/{main,test}/java/co/sohamds/spring/todo/docgen/`.

## 7-Area Checklist Results

| Area | Status | Notes / Citations |
| :--- | :--- | :--- |
| Correctness | WARN | AC-1 and AC-2 are met: all 5 endpoints and 3 `Todo` fields match the source. Overloaded handlers with non-literal paths can lose a row (S1, `JavaSourceScanner.java:120`). |
| Security | WARN | Redaction runs before escaping (`ApiModelMarkdownRenderer.java:81-89`), initializers never enter the model, and outside paths are hidden (`DocGeneratorMain.java:69-77`). A dotted key such as `api.key` is not redacted (S2, `SensitiveDataRedactor.java:37`). |
| Error Handling | WARN | Missing, empty, malformed, and unwritable cases are handled. The cause of a skipped file is discarded (S3, `JavaSourceScanner.java:166`). |
| Test Coverage | PASS | Covers the happy path, `Not Found` cases, malformed files, redaction, and repeat runs. S1 and S2 have no tests. The no-compiler branch (`DocGeneratorMain.java:33-36`) is untested, as accepted in `impl-plan.md`. |
| Code Clarity | PASS | Small classes with one responsibility each, clear names, and comments that explain why. |
| DRY Principle | PASS | Redaction, `Not Found` text, table rows, and annotation matching each have one implementation. |
| Dependency Safety | WARN | No dependency was added and `pom.xml` is unchanged. Existing dependencies are outdated (S4). |

## Detailed Findings

### Critical

None.

### Suggestion

- **S1: Overloaded handlers can collapse into one row** (`JavaSourceScanner.java:120`). `distinct()` removes endpoints with the same method, path, and handler. Two overloads mapped with different constants both become `GET`, `Not Found`, `P#over`, so only one is listed. Reproduced in this review; the current code is not affected.
  - Fix: remove duplicates only within a single mapping in `combine` (line 298), not across handlers, and add an overload test.
- **S2: Dotted sensitive names are not redacted** (`SensitiveDataRedactor.java:37`). The path `/api.key/{id}` is written unchanged. Reproduced in this review. It exposes a name, not a value, and the approved design ignores only `_` and `-`, so this is a gap in the design rule.
  - Fix: also strip `.` when checking path segments, add a test, and update the matching rule in `architecture.md` section 6.
- **S3: Skipped files give no reason** (`JavaSourceScanner.java:166`). `RuntimeException` is caught with I/O errors and dropped, so a parser or scanner fault looks the same as bad syntax.
  - Fix: add the exception class name, or the line number of the first syntax error, to the warning. Do not print source content.
- **S4: Existing dependencies are outdated** (`pom.xml:8`). Spring Boot 2.6.6 is past open-source support. It resolves H2 1.4.200, which is affected by CVE-2021-42392 and CVE-2022-23221, and Spring Security 5.6.2, which is affected by CVE-2022-22978. These come from reviewer knowledge, not a scan, and none were introduced by US-01.
  - Fix: handle in a separate upgrade story; `US-02` covers the dependency inventory. No change here, because the requirements fix the version at 2.6.6.

### Nice to Have

- **N1**: An I/O error while listing a folder stops the run with exit code 1 and no document, because `postVisitDirectory` is not overridden (`JavaSourceScanner.java:129-143`). NFR-1 favours skipping the folder and continuing. Found by reading the code, not reproduced.
- **N2**: Running from the wrong folder with default arguments writes a `Not Found` document under that folder and exits 0. AC-2 requires this and a warning is printed. Any future CI job should check for the warning.

## Required Before Step 7

None. S1 to S3 are small and can be fixed now or accepted as known limitations in the PR.
