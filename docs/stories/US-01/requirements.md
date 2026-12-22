# US-01: API & Domain Model Doc — Requirements

## Story Reference
- **Story ID**: `US-01`
- **Title**: API & Domain Model Doc
- **Source**: `docs/user-stories/US-01-api-and-model-doc-sync.md`
- **Target Codebase**: `spring-boot-todo-app/src/main/java` (Java 17, Spring Boot 2.6.6)
- **Generated Output**: `docs/generated/api-and-model.md`

## Clarifying Q&A & Assumptions
| # | Question | Resolution / Assumption |
|---|---|---|
| 1 | Which controller and mapping annotations should be scanned? | Scan `@Controller` and `@RestController` classes (e.g., `TodoController`) and Spring mapping annotations (`@GetMapping`, `@PostMapping`, `@PutMapping`, `@DeleteMapping`, `@PatchMapping`, `@RequestMapping`). Default an unparameterized `@GetMapping` (like `TodoController.index()`) to `/` when no path is specified. |
| 2 | Which JPA entity annotations and fields should be extracted? | Scan classes annotated with `@Entity` (`javax.persistence.Entity` or `jakarta.persistence.Entity`, e.g., `Todo`) and list declared instance fields with their types and key JPA annotations (`@Id`, `@GeneratedValue`). |
| 3 | What metadata header and formatting rules apply to `docs/generated/api-and-model.md`? | Follow `.cursor/rules/doc-sync-standards.mdc`: Confluence-compatible Markdown (headings + tables), metadata header containing source path and generator/story ID (`US-01`), and `Not Found` for any unavailable field. |
| 4 | How should missing source folders, empty scans, or sensitive keys be handled? | Never crash; still write `docs/generated/api-and-model.md` with `Not Found` in affected sections. Redact any sensitive key names (`password`, `secret`, `token`, `apiKey`, `credential`, `authorization`) as `[REDACTED]`. |

## Functional Requirements
- **FR-1 (Endpoint & Entity Extraction)**: Scan the configured Java source directory (defaulting to `spring-boot-todo-app/src/main/java`) to extract:
  1. Every Spring controller endpoint (`@Controller` / `@RestController`) with its HTTP method, resolved path, and handler signature (`ClassName#methodName`).
  2. Every JPA `@Entity` class with its declared fields (field name, type, and key annotations such as `@Id`).
- **FR-2 (Markdown Document Generation)**: Write a deterministic, Confluence-compatible Markdown document to `docs/generated/api-and-model.md` containing:
  1. A metadata header (`Source Path`, `Story ID: US-01`, `Generator`).
  2. Structured tables for **Controller Endpoints** and **Domain Entities**, rendering `Not Found` for any missing section, empty scan, or unavailable metadata field.

## Non-Functional Requirements
- **NFR-1 (Resilience & Determinism)**: Handle missing source directories, unreadable/malformed Java files, or zero matching classes without throwing unhandled exceptions—always writing `docs/generated/api-and-model.md` with `Not Found` in affected sections. Sort extracted classes, endpoints, and fields deterministically so repeated runs on unchanged code produce zero diff.
- **NFR-2 (Security & Accuracy)**: Never fabricate endpoints, entity fields, or metadata. Redact any sensitive key names or values (`password`, `secret`, `token`, `apiKey`, `credential`, `authorization`) as `[REDACTED]`, ensuring zero secrets appear in generated output.

## Acceptance Criteria
1. **AC-1 (Happy Path — Code-Backed Doc Generation)**:
   - **Given** `spring-boot-todo-app/src/main/java` contains `TodoController` (`@Controller`, 5 mapped endpoints) and `Todo` (`@Entity`, fields `id`, `todoItem`, `completed`),
   - **When** the US-01 generator is executed,
   - **Then** `docs/generated/api-and-model.md` is created/updated with the metadata header, all 5 controller endpoints (HTTP method, path, handler), and the `Todo` entity with all its fields, and re-running on unchanged code produces zero diff.
2. **AC-2 (Edge Case — Missing or Empty Source)**:
   - **Given** the target source folder does not exist or contains no matching controller or `@Entity` classes,
   - **When** the US-01 generator is executed,
   - **Then** the generator exits cleanly without crashing and still writes `docs/generated/api-and-model.md` with `Not Found` in the affected section(s).

## Out of Scope / Known Constraints
- **Out of Scope**: DTO/repository/service documentation, OpenAPI/Swagger spec generation, runtime reflection against a live Spring context, and automatic Confluence publishing (handled in Step 8 / separate stories).
- **Constraints**: Must remain compatible with Java 17 and Spring Boot 2.6.6 (`spring-boot-todo-app/pom.xml`) and require no hardcoded credentials or external network calls.
