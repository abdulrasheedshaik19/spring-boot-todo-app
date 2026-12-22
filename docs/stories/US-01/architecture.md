# US-01: API & Domain Model Doc — Architecture

- **Story ID**: `US-01`
- **Input**: `docs/stories/US-01/requirements.md`
- **Status**: Updated after Step 3 design review (`design-review.md`); pending human approval

## 1. Overview & Architectural Goals

A small command-line generator inside the existing Maven module. It parses Java source without starting Spring and writes `docs/generated/api-and-model.md`.

| Goal | Design decision | Traces to |
|---|---|---|
| Accurate extraction | Parse a syntax tree; never guess a value that is not a literal in the source | FR-1, NFR-2 |
| Zero diff on re-run | Explicit sorting, fixed formatting, no timestamps or absolute paths | FR-2, NFR-1 |
| Always produce a document | Missing, empty, or malformed input becomes `Not Found`, not an exception | NFR-1, AC-2 |
| No secrets in output | One redactor applied to every source-derived value | NFR-2 |
| Lean | Five classes in one package, no new dependencies | — |

## 2. Component Diagram

```mermaid
flowchart LR
    SRC["Java source directory"] --> SCAN["JavaSourceScanner"]
    MAIN["DocGeneratorMain"] --> SCAN
    SCAN --> MODEL["ApiModel"]
    MODEL --> RENDER["ApiModelMarkdownRenderer"]
    RED["SensitiveDataRedactor"] --> RENDER
    MAIN --> RENDER
    RENDER --> OUT["docs/generated/api-and-model.md"]
```

## 3. Key Components & Responsibilities

Package: `co.sohamds.spring.todo.docgen`, under `spring-boot-todo-app/src/main/java`.

| File | Single responsibility |
|---|---|
| `DocGeneratorMain.java` | Resolve arguments, run scan and render, write the file, set the exit code |
| `JavaSourceScanner.java` | Find and parse `.java` files; return a sorted `ApiModel` |
| `ApiModel.java` | Immutable Java records for endpoints, entities, fields, and skipped files |
| `ApiModelMarkdownRenderer.java` | Turn an `ApiModel` into Markdown; own the `Not Found` text and cell escaping |
| `SensitiveDataRedactor.java` | Replace sensitive names and values with `[REDACTED]` |

The classes carry no Spring stereotypes, so the running web app does not load them as beans.

**Command contract** (run from the repository root, after compiling):

```text
java -cp spring-boot-todo-app/target/classes co.sohamds.spring.todo.docgen.DocGeneratorMain [sourceDir] [outputFile]
```

Defaults: `spring-boot-todo-app/src/main/java` and `docs/generated/api-and-model.md`.

## 4. Data Flow

```mermaid
sequenceDiagram
    actor Dev as Developer
    participant Main as DocGeneratorMain
    participant Scan as JavaSourceScanner
    participant Render as ApiModelMarkdownRenderer
    participant Red as SensitiveDataRedactor
    participant File as Output file
    Dev->>Main: Run with optional paths
    Main->>Scan: scan(sourceDir)
    alt Directory missing or no matches
        Scan-->>Main: Empty ApiModel
    else Source found
        Scan->>Scan: Parse each file, extract, sort
        Scan-->>Main: Populated ApiModel
    end
    Main->>Render: render(model, source path)
    Render->>Red: Redact each source-derived value
    Red-->>Render: Safe value
    Render-->>Main: Markdown string
    Main->>File: Write UTF-8 with LF endings
    Main-->>Dev: Exit code and any warnings
```

### Extraction rules

| Item | Rule |
|---|---|
| Annotation matching | Match a fully qualified name, or a simple name backed by an explicit or wildcard import. Entities accept `javax.persistence` and `jakarta.persistence`. |
| Endpoint path | Join the class-level `@RequestMapping` prefix with the method path (`value` or `path`). No path resolves to `/`. Array values at either level produce one row per combination. Join with exactly one `/` and always start with `/`. |
| HTTP method | Taken from the mapping annotation. `@RequestMapping` uses its `method` values, or `ALL` if none are declared, because Spring then accepts every method. Methods declared on the class-level `@RequestMapping` are combined with those on the method. |
| Non-literal path | A constant or expression in the prefix or the method path makes the whole path `Not Found`; it is not evaluated. |
| Handler | `ClassName#methodName`; a nested class is shown as `Outer.Inner` |
| Not covered | Mappings inherited from a superclass or interface, and custom composed annotations |
| Entity fields | Declared instance fields only; static fields are excluded. Type is shown as written in source. |
| Key annotations | `@Id` and `@GeneratedValue`, names only. A field with neither shows `Not Found`. |

### Output structure

1. Title and metadata table: `Source Path`, `Story ID` (`US-01`), `Generator`.
2. **Controller Endpoints**: HTTP Method, Path, Handler.
3. **Domain Entities**: one subsection per entity with Field, Type, Key Annotations.

### Expected result for the current code

| Method | Path | Handler |
|---|---|---|
| GET | `/` | `TodoController#index` |
| POST | `/todoDelete/{id}` | `TodoController#delete` |
| POST | `/todoNew` | `TodoController#add` |
| POST | `/todoUpdate/{id}` | `TodoController#update` |
| GET | `/todos` | `TodoController#todos` |

Entity `co.sohamds.spring.todo.domain.Todo`: `completed` (`String`), `id` (`long`, `@Id`, `@GeneratedValue`), `todoItem` (`String`).

## 5. Deterministic Sorting

| Collection | Sort order |
|---|---|
| Source files | Relative path with `/` separators |
| Endpoints | Path, then HTTP method, then handler |
| Entities | Fully qualified class name |
| Fields | Field name |
| Key annotations | Fixed order: `@Id`, `@GeneratedValue` |

Sorting uses `String.compareTo`, which does not depend on locale. Case conversion uses `Locale.ROOT`. Output is UTF-8 with LF line endings.

## 6. Error Handling, Secret Redaction & `Not Found` Strategy

### Error handling

| Condition | Document | Exit code |
|---|---|---|
| Source directory missing | `Source Path` and both sections show `Not Found`; warning on stderr | 0 |
| Directory has no matching classes | Affected section shows `Not Found`; warning on stderr | 0 |
| Entity has no instance fields | One field row of `Not Found` | 0 |
| File unreadable or has syntax errors | File skipped; valid files still documented; a `Skipped Files` count is added to the metadata table | 0 |
| No JDK compiler available (running on a JRE) | Not written; clear message on stderr | 1 |
| Output file cannot be written | Not written; clear message on stderr | 1 |

- Each file is parsed separately, so one bad file cannot affect the others.
- The parser does not throw on bad syntax; it returns a partial tree. The scanner must collect diagnostics for each file and skip the file if any has kind `ERROR`.
- The document is rendered fully in memory before the output file is opened, and missing parent folders are created.
- `Skipped Files` appears only when the count is above zero, so an incomplete document is never presented as complete.
- Warnings name the relative file path and never print source content.

### Secret redaction

- **Terms**: `password`, `secret`, `token`, `apiKey`, `credential`, `authorization`.
- **Matching**: case-insensitive "contains", ignoring `_` and `-`, so `API_KEY` and `userPassword` both match.
- **Scope**: every value taken from source, plus the displayed source path. The matching identifier or path segment is replaced whole: `/reset/token/{id}` becomes `/reset/[REDACTED]/{id}`.
- **Values**: field initializers and annotation arguments other than mapping paths and methods are never put in the model.
- **Order**: redact first, then escape Markdown characters such as `|`.
- **Trade-off**: harmless names such as `tokenizer` are also redacted. This favours safety over completeness.

An absolute source path is shown relative to the working directory, or as `Not Found` if that is not possible, so usernames do not leak.

## 7. Technology & Library Choices

| Choice | Rationale | Rejected alternative |
|---|---|---|
| Java 17 in the existing module | Matches the codebase and its JUnit setup | Node script: adds a second toolchain for application code |
| JDK Compiler Tree API (`com.sun.source`), parse only | A real Java parser with no new dependency; handles comments, multi-line annotations, and generics | Regex: fragile. JavaParser: extra dependency. Reflection: excluded by requirements |
| JUnit 5 through `spring-boot-starter-test` | Already in `pom.xml` | — |

**Constraints to respect**

- The generator needs a JDK, not a JRE.
- Build with JDK 17. On JDK 21 the managed Lombok 1.18.22 fails to compile the project; add `-Dlombok.version=1.18.36` to the Maven command there.
- Use only the exported `com.sun.source.*` and `javax.tools` packages, which need no `--add-exports`. Do not use the internal `com.sun.tools.javac.*` subpackages.
- Parse only, with `-proc:none`: no type resolution and no annotation processing, so Lombok does not run and its generated members are not reported.
- The second `main` method needs no `pom.xml` change: the Spring Boot plugin still selects `SpringBootTodoAppApplication`, confirmed in Step 3. Step 7 rechecks `Start-Class` in the jar manifest.

## 8. Testing Strategy

| Level | Coverage |
|---|---|
| Unit: scanner | Prefix joining, default `/`, path arrays at both levels, `ALL`, class-level methods, non-literal prefix and path, nested class, both persistence packages, static field exclusion, annotations inside comments ignored |
| Unit: redactor | Every term, case and separator variants, path segments, safe names unchanged |
| Unit: renderer | Metadata, `Not Found` sections, `\|` escaping, `Skipped Files` shown only when needed |
| Integration: AC-1 | Real source gives exactly the 5 endpoints and 3 `Todo` fields above; two runs are byte-identical |
| Integration: AC-2 | Missing directory, empty directory, and a malformed file beside a valid one all exit 0 and write the document |
| Doc quality | Every row traces to source; no sensitive terms or absolute paths in the output |

Tests use JUnit `@TempDir` and plain classes, with no Spring context.

- Maven runs tests from `spring-boot-todo-app/`, not the repository root. Tests therefore pass explicit paths: `src/main/java` for real source, and an output file in `@TempDir`. They never write to the committed document.
- A source folder in `@TempDir` is outside the working directory, so its `Source Path` is expected to be `Not Found`.
- Byte comparison applies to two fresh runs. To compare with the committed document, use `git diff`, because Git may check the file out with CRLF line endings on Windows.

## 9. Risks & Decisions

| # | Item | Handling |
|---|---|---|
| 1 | No JDK or Maven on `PATH`, and the Maven wrapper lacks `.mvn/`. IntelliJ IDEA 2025.1 bundles JDK 21 and Maven 3. | **Open, human decision**: install JDK 17 (recommended), or use the bundled tools with the Lombok override in section 7 |
| 2 | Stale classes in `target/` could hide missing source | Run `mvn clean test` for verification evidence |
| 3 | `Skipped Files` is a small addition to the metadata header in FR-2 | Accepted in Step 3, subject to human approval |
| 4 | Fields are listed alphabetically, not in declaration order | Accepted in Step 3, subject to human approval |
| 5 | Generator classes ship inside the application jar | Accepted: small, not Spring beans, no new dependencies |
