# US-01: API & Domain Model Doc — Implementation Plan

- **Story ID**: `US-01`
- **Inputs**: `requirements.md`, `architecture.md`, `design-review.md` in this folder
- **Human approval**: Pending

`architecture.md` sections 4–6 are the source of truth for extraction, sorting, error, and redaction rules. This plan refers to them rather than repeating them.

Path shorthand, relative to the repository root:

- `MAIN` = `spring-boot-todo-app/src/main/java/co/sohamds/spring/todo/docgen`
- `TEST` = `spring-boot-todo-app/src/test/java/co/sohamds/spring/todo/docgen`

## 1. Execution Order Summary

```mermaid
flowchart LR
    T1["T1 Build baseline"] --> T2["T2 ApiModel"]
    T1 --> T3["T3 Redactor + tests"]
    T2 --> T4["T4 Scanner + tests"]
    T2 --> T5["T5 Renderer + tests"]
    T3 --> T5
    T4 --> T6["T6 DocGeneratorMain"]
    T5 --> T6
    T6 --> T7["T7 Integration tests"]
    T7 --> T8["T8 Generate document"]
    T8 --> T9["T9 Final checks"]
```

| Phase | Tasks | Parallel? |
|---|---|---|
| 1. Baseline | T1 | No |
| 2. Foundations | T2, T3 | Yes |
| 3. Core logic | T4, T5 | Yes, once their blockers are done |
| 4. Entry point | T6 | No |
| 5. Proof and output | T7, T8, T9 | No, strictly in order |

Parallel tasks touch different files, but Maven runs must not overlap because they share `target/`.

## 2. Task Table

| Task ID | Priority | Description | Files to Create/Modify | Blocked By | Verification Criteria |
|---|---|---|---|---|---|
| T1 | P0 | Set up the build session (section 4) and run the existing test before any code change. | None | Step 4 approval | `BUILD SUCCESS`; the existing test passes |
| T2 | P0 | Add immutable records for endpoints, entities, fields, and the skipped-file count. Copy lists defensively. A missing value is represented as absent, not as display text. | `MAIN/ApiModel.java` | T1 | Compiles; no `Not Found` text in the model |
| T3 | P0 | Add the single redaction helper for names, types, and path segments, with unit tests. | `MAIN/SensitiveDataRedactor.java`, `TEST/SensitiveDataRedactorTest.java` | T1 | Redactor tests in section 3 pass |
| T4 | P0 | Parse each file with `com.sun.source` (parse only, `-proc:none`). Skip a file that has any `ERROR` diagnostic. Extract and sort endpoints and entities. | `MAIN/JavaSourceScanner.java`, `TEST/JavaSourceScannerTest.java` | T2 | Scanner tests in section 3 pass; no `com.sun.tools.javac.*` imports |
| T5 | P0 | Render the metadata and tables with LF endings. Redact first, then escape. Own the `Not Found` text. | `MAIN/ApiModelMarkdownRenderer.java`, `TEST/ApiModelMarkdownRendererTest.java` | T2, T3 | Renderer tests in section 3 pass |
| T6 | P0 | Resolve arguments and defaults, make the source path safe to display, scan, render in memory, create parent folders, and write UTF-8. Keep the logic in a method that returns the exit code; only `main` calls `System.exit`. | `MAIN/DocGeneratorMain.java` | T4, T5 | Compiles; exit codes match `architecture.md` section 6 |
| T7 | P0 | Add integration tests for AC-1, AC-2, malformed files, redaction, and repeat runs. | `TEST/DocGeneratorIntegrationTest.java` | T6 | Integration tests in section 3 pass; full `clean test` passes |
| T8 | P0 | Run the generator from the repository root with default arguments. Do not edit the output by hand. | `docs/generated/api-and-model.md` | T7 | Matches the expected result in section 5; a second run gives the same SHA-256 hash |
| T9 | P1 | Check scope and secrets, and restore tracked `target/` files (R1). | None | T8 | `git status` shows only planned US-01 files plus changes that existed before Step 5; no `pom.xml` change |

`CHANGELOG.md` is updated in Step 8, not here.

## 3. Test Plan

JUnit 5 only, with `@TempDir` and no Spring context. Fixtures are small Java source strings with obviously fake values.

| Test class | Cases | Traces to |
|---|---|---|
| `SensitiveDataRedactorTest` | All six terms; case, `_`, and `-` variants; only the matching path segment replaced; safe names unchanged | NFR-2 |
| `JavaSourceScannerTest` | Default `/`; prefix joining; path arrays at both levels; `ALL`; class-level methods; non-literal prefix and path left absent; nested class name | FR-1 |
| `JavaSourceScannerTest` | `javax` and `jakarta` entities; static fields excluded; same-named annotation from another package ignored; annotations in comments ignored; sort order | FR-1, NFR-1 |
| `ApiModelMarkdownRendererTest` | Metadata rows; `Not Found` for each empty section and missing value; pipe escaping; `Skipped Files` only above zero; LF only | FR-2, NFR-1 |
| `DocGeneratorIntegrationTest` | **AC-1**: real source gives exactly 5 endpoints and the 3 `Todo` fields | AC-1 |
| `DocGeneratorIntegrationTest` | **Zero diff**: two runs on unchanged source give identical bytes | AC-1, NFR-1 |
| `DocGeneratorIntegrationTest` | **AC-2**: missing folder, empty folder, controllers only, and entities only; each returns 0, writes the file, and shows `Not Found` where data is missing | AC-2 |
| `DocGeneratorIntegrationTest` | **Malformed file** beside a valid one: returns 0, valid content kept, `Skipped Files` is 1 | NFR-1 |
| `DocGeneratorIntegrationTest` | **Redaction**: a sensitive field name and path segment become `[REDACTED]`; a fake field initializer value never appears | NFR-2 |
| `DocGeneratorIntegrationTest` | **Unwritable output**: the output path is an existing directory; returns 1 without an unhandled exception | NFR-1 |

Integration tests pass `src/main/java` explicitly, because Maven runs them from the module folder. They write only to `@TempDir`, never to the committed document.

The "no compiler available" case needs a JRE to reproduce, so it is checked by code review, not by an automated test.

## 4. Build, Test & Generate Commands

Run in PowerShell from the repository root. JDK 17 was not found on this machine, so these commands use the JDK 21 and Maven bundled with IntelliJ IDEA. Both paths were confirmed to exist.

```powershell
$idea = "C:\Program Files\JetBrains\IntelliJ IDEA Community Edition 2025.1"
$env:JAVA_HOME = "$idea\jbr"
$mvn = "$idea\plugins\maven\lib\maven3\bin\mvn.cmd"

# Build and run all tests
& $mvn -f "spring-boot-todo-app/pom.xml" "-Dlombok.version=1.18.36" clean test

# Generate the document (T8), then repeat to confirm the hash does not change
& "$env:JAVA_HOME\bin\java.exe" -cp "spring-boot-todo-app/target/classes" co.sohamds.spring.todo.docgen.DocGeneratorMain
Get-FileHash "docs/generated/api-and-model.md"
```

- Keep the quotes around `-Dlombok.version=1.18.36`; Windows PowerShell can split an unquoted argument at the dot.
- `JAVA_HOME` is set for the current session only.
- If JDK 17 is installed, point `JAVA_HOME` to it and drop the Lombok override. That combination has not been tested here.
- For a single test class, add `"-Dtest=<ClassName>"`.

## 5. Expected Document Content

Checked against the current `TodoController.java` and `Todo.java`. This is for comparison only; the document must come from the generator.

| HTTP Method | Path | Handler |
|---|---|---|
| GET | `/` | `TodoController#index` |
| POST | `/todoDelete/{id}` | `TodoController#delete` |
| POST | `/todoNew` | `TodoController#add` |
| POST | `/todoUpdate/{id}` | `TodoController#update` |
| GET | `/todos` | `TodoController#todos` |

| `Todo` field | Type | Key Annotations |
|---|---|---|
| `completed` | `String` | `Not Found` |
| `id` | `long` | `@Id`, `@GeneratedValue` |
| `todoItem` | `String` | `Not Found` |

The metadata shows `Source Path` as `spring-boot-todo-app/src/main/java`, `Story ID` as `US-01`, and the generator name. There is no `Skipped Files` row, timestamp, or absolute path.

## 6. Blocked Tasks Callout

- **All tasks** wait for human approval of this plan.
- **T2 and T3** wait for T1, so that a build environment failure is not mistaken for a code failure.
- **T5** needs both T2 and T3. **T4** needs only T2.
- **T6** needs both T4 and T5.
- **T8** waits for T7, so the committed document comes from tested code.

## 7. Rollback / Risk Notes

| # | Risk | Handling |
|---|---|---|
| R1 | Files under `spring-boot-todo-app/target/` are tracked in Git although `.gitignore` lists the folder, so `clean test` deletes or changes them. | They had no uncommitted changes when this plan was written. After the last build, run `git restore -- spring-boot-todo-app/target`. Do not commit them. Untracking the folder is a separate decision for the human. |
| R2 | Tests run on JDK 21 and Lombok 1.18.36, not the declared versions. | State the versions used in the Step 7 report. The compiler still targets Java 17. |
| R3 | A wrong working directory would replace the document with `Not Found` and still exit 0. | Run T8 from the repository root, and check for stderr warnings and the section 5 content. |
| R4 | Git may convert the document to CRLF on checkout. | Compare hashes only between two fresh runs; otherwise use `git diff`. |
| R5 | Unrelated uncommitted changes already exist under `.cursor/` and `docs/`. | Leave them alone in Step 5. Review what belongs in the commit at Step 8. |

**Rollback**: delete the two `docgen` folders and `docs/generated/api-and-model.md`. No existing application code, configuration, or data changes, so nothing else needs reverting.
