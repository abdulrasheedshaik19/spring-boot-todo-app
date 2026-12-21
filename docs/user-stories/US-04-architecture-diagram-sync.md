# US-04: Architecture Diagram Doc

## User Story
**As a** new engineer on `spring-boot-todo-app`,
**I want** a generated Mermaid diagram of the app's layers,
**So that** I can see how controllers, repositories, entities, and templates connect.

## Acceptance Criteria
1. Running the generator writes `docs/generated/architecture-overview.md` containing a Mermaid diagram of the controllers, repositories, entities, and Thymeleaf templates found in the code.
2. Any layer not present in the code (for example, no `@Service` classes) is listed as `Not Found` in the diagram's responsibility table.
