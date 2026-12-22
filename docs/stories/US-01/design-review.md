# US-01: API & Domain Model Doc — Design Review

- **Story ID**: `US-01`
- **Reviewed**: `docs/stories/US-01/architecture.md` against `docs/stories/US-01/requirements.md`
- **Review date**: 2026-12-22
- **Human approval**: Pending

## 1. Summary & Verdict

**Verdict: Approve with Changes.** The changes are already applied to `architecture.md`.

The design is lean, adds no dependencies, and covers every requirement. The main problem is the build environment: the only JDK found on this machine cannot compile the project as it stands. A tested workaround needs no repository change. The other findings are gaps in the extraction and error-handling rules.

## 2. Requirement Traceability

| Requirement | Covered by | Result |
|---|---|---|
| FR-1 | `JavaSourceScanner`, extraction rules | Covered; path rules tightened (DR-05) |
| FR-2 | `ApiModelMarkdownRenderer`, output structure | Covered |
| NFR-1 | Error table, sorting rules | Covered after DR-02, DR-04, DR-06 |
| NFR-2 | `SensitiveDataRedactor`, literal-only extraction | Covered |
| AC-1 | Integration test on real source | Covered after DR-03; expected table matches `TodoController` and `Todo` |
| AC-2 | Integration test on missing and empty source | Covered |

## 3. Checks Performed

Run in a temporary copy of the module, since deleted. No repository files were changed by these checks.

| Check | Result |
|---|---|
| `java`, `javac`, `mvn` on `PATH`; `JAVA_HOME` | None available; `JAVA_HOME` unset |
| JDK and Maven search in common install folders | Only the ones bundled with IntelliJ IDEA 2025.1: JDK 21.0.6 and Maven 3 |
| Unmodified build on JDK 21 | Fails: `NoSuchFieldError` on `JCImport.qualid`, from the managed Lombok 1.18.22 |
| Same build with `-Dlombok.version=1.18.36` | `BUILD SUCCESS`; the existing test passes |
| `package` with a second `main` class added | `Start-Class` is still `SpringBootTodoAppApplication` |
| `com.sun.source` parse of `TodoController` and `Todo` | Works with no extra flags; 5 controller methods found |
| `com.sun.source` parse of a malformed file | No exception; returns a partial tree and 3 error diagnostics |

JDK 17 was not tested because it is not installed.

## 4. Findings

| ID | Severity | Area | Risk / Gap | Recommendation | Status |
|---|---|---|---|---|---|
| DR-01 | High | Build environment | The only JDK found is 21, and Lombok 1.18.22 fails on it, so Steps 5 and 7 cannot build. The Maven wrapper also lacks `.mvn/`. | Use JDK 17, or JDK 21 with `-Dlombok.version=1.18.36` on the command line. | Workaround tested; choice open (section 6) |
| DR-02 | High | Error handling | The parser does not throw on bad syntax. Without a diagnostics check, a malformed file would be documented from a partial tree. | Collect diagnostics per file; skip the file on any error. | Applied |
| DR-03 | Medium | Testability | Maven runs tests from the module folder, so the default paths, which assume the repository root, would not resolve. AC-1 could test an empty scan. | Tests pass explicit paths and never write to the committed document. | Applied |
| DR-04 | Medium | Error handling | A mistyped path or wrong working directory replaces a good document with `Not Found` and exits 0, as AC-2 requires. | Keep exit 0, but warn on stderr. | Applied |
| DR-05 | Medium | Extraction | Unspecified: class-level path arrays, slash joining, a non-literal prefix, class-level `method`, nested classes. | Define each rule. | Applied |
| DR-06 | Low | Determinism | `core.autocrlf` is `true` and there is no `.gitattributes`, so a checkout may convert the document to CRLF while the generator writes LF. | Compare using `git diff`, which normalizes line endings; byte comparison only between two fresh runs. | Applied |
| DR-07 | Low | Error handling | An interrupted write could leave a truncated document. | Render fully in memory before writing. | Applied |
| DR-08 | Low | Packaging | A second `main` could make the Spring Boot plugin's main class ambiguous. | No `pom.xml` change; the plugin picks the `@SpringBootApplication` class. Recheck `Start-Class` in Step 7. | Closed by test |
| DR-09 | Low | JDK API | Concern that `com.sun.source` is a JDK internal API. | It is exported by the `jdk.compiler` module, so no `--add-exports` is needed. Do not use `com.sun.tools.javac.*` subpackages, which are internal. | Closed by test on JDK 21 |
| DR-10 | Low | Packaging | The generator classes ship inside the application jar. | Accept: small, not Spring beans, no new dependencies. A separate module is not justified for this story. | Accepted |

**Security**: no secret exposure found in the design. The generator reads only `.java` files, so `application.properties` is never opened, and it makes no network calls.

## 5. Agreed Design Decisions

These are proposed until the human approves this step.

- **ADR-1**: Parse with `com.sun.source`, using only exported packages. No new dependency.
- **ADR-2**: Keep the generator in the existing module, with no `pom.xml` change.
- **ADR-3**: Skip any file with a syntax error, and show a `Skipped Files` count when it is above zero. This is a small addition to the FR-2 header that stops an incomplete document from looking complete.
- **ADR-4**: List fields alphabetically, as NFR-1 asks for sorted fields. Declaration order is not kept.
- **ADR-5**: Render a non-literal path as `Not Found` rather than evaluating it.
- **ADR-6**: Exit 0 with a warning when source is missing or empty; exit 1 only when no document can be written.

## 6. Decision for the Human Reviewer

**Which JDK should Steps 5 and 7 use?**

- **JDK 17 (recommended)**: matches the project target and should need no workaround. It must be installed first.
- **Bundled JDK 21 with `-Dlombok.version=1.18.36`**: works now with no install or repository change, but tests run on a different JDK and Lombok version from the ones the project declares.
