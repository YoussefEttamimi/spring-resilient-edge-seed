## What does this PR do?

<!-- Brief description of the change -->

## How was it tested?

- [ ] `./mvnw clean verify` passes locally
- [ ] Manual test with `./mvnw spring-boot:run -Dspring-boot.run.profiles=dev`

## Checklist

- [ ] No secrets or credentials added
- [ ] New classes follow the hexagonal architecture (domain has no Spring/JPA imports)
- [ ] New Liquibase changeset added if schema changed (never modify `ddl-auto`)
