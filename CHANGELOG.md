# Changelog

All notable changes to this project will be documented in this file.

## [Unreleased]
- **US-01 (Automated API Endpoint & Domain Model Doc Sync)**: Added a zero-dependency Java 17 AST-based documentation generator (`co.sohamds.spring.todo.docgen`) that extracts Spring controller endpoints and JPA `@Entity` fields into deterministic, secret-redacted Markdown at `docs/generated/api-and-model.md`, with 61 new unit/integration tests covering happy path, `Not Found` edge cases, malformed files, and redaction.
- Initialized Cursor Agentic SDLC pipeline (rules, agents, commands, skills, hooks) and 5 lean Automated Documentation Sync user stories (`US-01`–`US-05`).
