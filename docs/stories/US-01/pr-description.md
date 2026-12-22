## Summary
Implemented `US-01` (Automated API Endpoint & Domain Model Doc Sync) by adding a lightweight, zero-dependency Java 17 CLI documentation generator under `co.sohamds.spring.todo.docgen`. It parses Java source files via the JDK Compiler Tree API (`com.sun.source`, parse-only) without starting Spring, extracts Spring controller endpoints and JPA `@Entity` fields, redacts sensitive identifiers, and writes deterministic, Confluence-compatible Markdown to `docs/generated/api-and-model.md`. Missing, empty, or malformed inputs are handled gracefully by rendering `Not Found` in affected sections.

## Changes Made
- `spring-boot-todo-app/src/main/java/co/sohamds/spring/todo/docgen/ApiModel.java` — Added immutable Java records for extracted endpoints, entities, fields, and skipped-file counts.
- `spring-boot-todo-app/src/main/java/co/sohamds/spring/todo/docgen/SensitiveDataRedactor.java` — Added redaction helper replacing sensitive terms (`password`, `secret`, `token`, `apiKey`, `credential`, `authorization`) with `[REDACTED]`.
- `spring-boot-todo-app/src/main/java/co/sohamds/spring/todo/docgen/JavaSourceScanner.java` — Added AST-based Java source scanner for `@Controller`/`@RestController` mappings and `@Entity` instance fields with deterministic sorting and per-file error isolation.
- `spring-boot-todo-app/src/main/java/co/sohamds/spring/todo/docgen/ApiModelMarkdownRenderer.java` — Added Confluence-compatible Markdown renderer with metadata header, `Not Found` handling, redaction-before-escaping, and LF line endings.
- `spring-boot-todo-app/src/main/java/co/sohamds/spring/todo/docgen/DocGeneratorMain.java` — Added CLI entry point resolving default/custom paths, safe relative source path display, and exit codes.
- `spring-boot-todo-app/src/test/java/co/sohamds/spring/todo/docgen/SensitiveDataRedactorTest.java` — Added 21 unit tests for sensitive term matching, case/separator variants, and path segment redaction.
- `spring-boot-todo-app/src/test/java/co/sohamds/spring/todo/docgen/JavaSourceScannerTest.java` — Added 23 unit tests for endpoint/entity extraction, non-literal paths, `javax`/`jakarta` entities, and deterministic sorting.
- `spring-boot-todo-app/src/test/java/co/sohamds/spring/todo/docgen/ApiModelMarkdownRendererTest.java` — Added 6 unit tests for metadata rendering, `Not Found` sections, pipe escaping, and `Skipped Files` display.
- `spring-boot-todo-app/src/test/java/co/sohamds/spring/todo/docgen/DocGeneratorIntegrationTest.java` — Added 11 integration tests covering AC-1, AC-2, zero-diff repeat runs, malformed files, redaction, and unwritable output paths.
- `docs/generated/api-and-model.md` — Generated API & Domain Model documentation for `TodoController` (5 endpoints) and `Todo` (3 fields).
- `docs/stories/US-01/` — Recorded full SDLC artifacts (`requirements.md`, `architecture.md`, `design-review.md`, `impl-plan.md`, `code-review.md`, `verification-report.md`, `pr-description.md`, `confluence-summary.md`, `status.md`).
- `CHANGELOG.md` — Added `US-01` entry under `## [Unreleased]`.

## Test Evidence
Verified on branch `feat/us-01-api-model-doc-sync` using JetBrains Runtime 21.0.6, Maven 3.9.9, and `-Dlombok.version=1.18.36` (targeting Java 17):

```text
[INFO] Tests run: 6, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 0.033 s - in co.sohamds.spring.todo.docgen.ApiModelMarkdownRendererTest
[INFO] Tests run: 11, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 1.995 s - in co.sohamds.spring.todo.docgen.DocGeneratorIntegrationTest
[INFO] Tests run: 23, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 3.596 s - in co.sohamds.spring.todo.docgen.JavaSourceScannerTest
[INFO] Tests run: 21, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 0.049 s - in co.sohamds.spring.todo.docgen.SensitiveDataRedactorTest
[INFO] Tests run: 1, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 7.817 s - in co.sohamds.spring.todo.SpringBootTodoAppApplicationTests
[INFO] Tests run: 62, Failures: 0, Errors: 0, Skipped: 0
[INFO] BUILD SUCCESS
[INFO] Total time:  23.160 s
```

- **Documentation Content Quality Audit**: PASS — all 5 `TodoController` endpoints and 3 `Todo` entity fields match live source; missing/empty/malformed source edge cases exit 0 and render `Not Found`; zero secrets or absolute paths in output; deterministic repeat runs produce identical SHA-256 (`DA2D77E84E33982A4579C9315463B2335985A6F5C568E976E93E1EFE342A0D8D`).

## Known Limitations
- **Out of Scope**: DTO/repository/service documentation, OpenAPI/Swagger spec generation, inherited/composed mapping annotations, and runtime Spring context reflection.
- **Open Code Review Suggestions (non-blocking)**:
  - Overloaded handlers with non-literal paths can collapse into a single row (`JavaSourceScanner.java`).
  - Dotted sensitive names (e.g., `api.key`) are not redacted; current rule normalizes `_` and `-` only (`SensitiveDataRedactor.java`).
  - Skipped-file warnings do not include the underlying exception class or syntax error line number (`JavaSourceScanner.java`).
- **Environment & Untested Branch**: Verified on JDK 21 with `-Dlombok.version=1.18.36` (JDK 17 was not installed locally); the "no JDK compiler available (JRE)" branch is verified by code review rather than an automated test.
- **Existing Dependencies**: Spring Boot 2.6.6 and its managed dependencies remain unchanged per story constraints (dependency inventory is planned for `US-02`).

## Reviewer Checklist
- [ ] Functional & non-functional requirements in `requirements.md` are satisfied
- [ ] Architecture and design review decisions in `architecture.md` / `design-review.md` are followed
- [ ] No secrets or credentials are exposed in code or generated docs
- [ ] Unit, integration, and `Not Found` edge-case tests pass
- [ ] Generated documentation is accurate and synced (local + Confluence if configured)
- [ ] `CHANGELOG.md` is updated
