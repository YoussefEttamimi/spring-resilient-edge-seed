# Contributing

Thank you for considering a contribution to this seed project!

## Prerequisites

- JDK 21 (`sdk install java 21.0.11-tem` via [SDKMAN](https://sdkman.io))
- No Maven installation needed — `./mvnw` downloads it automatically
- No Docker needed for development — H2 is used in `dev`/`test` profiles

## Local setup

```bash
git clone https://github.com/YOUR_USERNAME/spring-resilient-edge-seed.git
cd spring-resilient-edge-seed
chmod +x mvnw

# Run all tests
./mvnw clean verify

# Start the app (H2, no Docker)
./mvnw spring-boot:run -Dspring-boot.run.profiles=dev
```

Open `http://localhost:8080/swagger-ui.html` to explore the API.

## Architecture rules

This project follows **Hexagonal Architecture**. Before submitting code, verify:

1. `domain/` has **zero** imports from Spring, JPA, or any framework.
2. `application/` imports only `domain/` — never `infrastructure/`.
3. Any new database table must have a **Liquibase changeset** in `src/main/resources/db/changelog/`. Never change `ddl-auto` from `validate`.
4. New external HTTP calls must be wrapped with `@CircuitBreaker` and include a fallback method.

## Running tests

```bash
# All tests
./mvnw clean verify

# Single test class
./mvnw test -Dtest=InstitutionRepositoryTest
```

## Opening a PR

1. Fork the repo and create a branch from `main`.
2. Make your change, including tests.
3. Verify `./mvnw clean verify` passes.
4. Open a PR — the template will guide you through the description.

## Reporting issues

Use GitHub Issues. Please include:
- Java version (`java -version`)
- Steps to reproduce
- Expected vs actual behavior
