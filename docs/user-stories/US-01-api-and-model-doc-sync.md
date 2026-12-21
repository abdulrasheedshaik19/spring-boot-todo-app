# US-01: API & Domain Model Doc

## User Story
**As a** reviewer of `spring-boot-todo-app`,
**I want** a generated doc listing the controller endpoints and JPA entities,
**So that** the API and data model are documented from code, not by hand.

## Acceptance Criteria
1. Running the generator writes `docs/generated/api-and-model.md` listing each controller endpoint (HTTP method, path, handler) and each `@Entity` with its fields.
2. If the source folder is missing or has no matching classes, the doc is still written with `Not Found` in the affected sections, and the generator does not crash.
