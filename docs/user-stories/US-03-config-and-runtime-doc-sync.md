# US-03: Configuration Doc with Secret Redaction

## User Story
**As a** DevOps engineer deploying `spring-boot-todo-app`,
**I want** a generated doc of `application.properties` settings with secrets hidden,
**So that** config is documented without leaking credentials.

## Acceptance Criteria
1. Running the generator writes `docs/generated/configuration.md` listing every key and value from `src/main/resources/application.properties`.
2. Values for keys containing `password`, `secret`, `token`, or `apikey` show as `[REDACTED]`, and a missing properties file produces `Not Found` instead of a crash.
