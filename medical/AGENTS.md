# Repository Guidelines

## Project Structure & Module Organization

This Java 21 Spring Boot API uses Gradle and PostgreSQL. Paths below are relative to `medical/`, the Git repository root.

- `src/main/java/net/codejava/medical/`: controllers, services, repositories, entities, DTOs, security, exceptions, and shared utilities. Domain subpackages group authentication, appointments, doctors, patients, and medical records.
- `src/main/resources/`: application profiles and Flyway SQL under `db/migration/`.
- `src/test/java/net/codejava/medical/`: application context and authentication integration tests.
- `scripts/db/`: seed and verification scripts; consult its `README.md` before running them.
- `docker-compose.yml`: local PostgreSQL service. `build/`, `bin/`, and `.gradle/` contain generated output.

## Build, Test, and Development Commands

Run from `medical/` with JDK 21 installed:

- `docker compose up -d postgres_db`: start PostgreSQL on host port 5435.
- `.\gradlew.bat bootRun`: run the API with the default `dev` profile; Flyway applies migrations at startup.
- `.\gradlew.bat build`: compile, run tests, and package the application.
- `.\gradlew.bat test`: run all JUnit tests.
- `.\gradlew.bat test --tests "net.codejava.medical.AuthIntegrationTests"`: run authentication integration tests only.

On Unix-like systems, substitute `./gradlew` for `.\gradlew.bat`.

## Coding Style & Naming Conventions

Match existing Java style: four-space indentation, same-line opening braces, `PascalCase` classes, `camelCase` members, and `UPPER_SNAKE_CASE` constants. Use suffixes such as `Controller`, `Service`, `Repository`, `Request`, and `Response`. Keep HTTP handling in controllers, business rules and transactions in services, and persistence in repositories. Follow existing Lombok constructor-injection patterns. No formatter or lint plugin is configured.

## Testing Guidelines

Tests use JUnit Jupiter and Spring Boot testing support. Name classes `*Tests` and methods after the behavior verified. Integration tests require reachable PostgreSQL and migrated security roles; use a dedicated development/test database. Cover changed business rules, authorization, and failure paths. No coverage threshold is configured.

## Commit & Pull Request Guidelines

There are no commits yet. Use focused commits with concise imperative subjects, such as `Fix appointment capacity validation`. Pull requests should describe behavior changes, link relevant issues, and report validation commands and results. Explain schema/configuration changes and include request/response examples for API changes.

## Security & Configuration

Keep real database credentials and JWT secrets outside version control; use environment overrides. Add schema changes as new `V<number>__description.sql` migrations. Do not rewrite applied migrations or alter Flyway history to bypass failures.
