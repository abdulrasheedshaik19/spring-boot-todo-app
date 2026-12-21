# US-02: Dependency Inventory Doc

## User Story
**As a** tech lead of `spring-boot-todo-app`,
**I want** a generated doc listing the Spring Boot version, Java version, and dependencies from `pom.xml`,
**So that** the team can see what the app depends on at a glance.

## Acceptance Criteria
1. Running the generator writes `docs/generated/dependencies.md` with the parent Spring Boot version, Java version, and each dependency's `groupId`, `artifactId`, and scope.
2. If `pom.xml` is missing or a field is absent, that value is shown as `Not Found` and the generator does not crash.
