# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Context

REST API of **PrixPierre**, a fictional real-estate data SaaS used as training material ("Claude AI pour la tech Flash"). All data is generated. Code, identifiers, SQL columns, test names and error messages are in French (`annonce`, `ville`, `prix`, `lister`, `detail`…); keep that convention.

Sibling repos: `prixpierre-web` (Angular front that consumes this API through a `/api` proxy) and `prixpierre-data` (full dataset and analysis tools, not in this workspace).

## Commands

```
./mvnw test                                            # all tests (mvnw.cmd on Windows)
./mvnw test -Dtest=AnnonceControllerTest               # one test class
./mvnw test -Dtest=AnnonceControllerTest#filtreParVille  # one test method
./mvnw spring-boot:run                                 # API on http://localhost:8080
```

Java 21, Spring Boot 4 (`spring-boot-starter-webmvc`, `spring-boot-starter-jdbc`). No linter or formatter is configured.

## Architecture

- Package-by-feature under `fr.prixpierre.api`: each feature (currently only `annonce`) holds its record, repository and controller together.
- **No JPA.** Persistence is plain SQL through Spring's `JdbcClient`, mapping rows straight into Java records with `.query(Annonce.class)` (snake_case columns map to camelCase record components). Repositories are `@Repository` classes, not Spring Data interfaces.
- **Database** is in-memory H2 (`application.properties`), rebuilt on every startup from `src/main/resources/schema.sql` then `data.sql` (`spring.sql.init.mode=always`). There are no migrations: schema changes go directly into `schema.sql`, and seed data into `data.sql`.
- Domain objects are Java records serialized as-is to JSON; record component names are the JSON contract the front's `Annonce` interface (`prixpierre-web/src/app/annonces/annonce.ts`) mirrors. Renaming a component breaks the front. Derived values such as `Annonce.prixAuM2()` are plain methods, not record components, so they are not in the JSON; the front recomputes price per m² itself.
- Errors: a missing resource throws `ResponseStatusException(HttpStatus.NOT_FOUND, ...)`; there is no global exception handler.
- `historique_prix` (price changes for 16 listings) exists in the schema and seed data but no route exposes it yet.

## Tests

`@SpringBootTest` + `@AutoConfigureMockMvc` integration tests that run against the real seeded H2 database, so they assert on actual seed values (40 listings, `PP-001669` in Lyon at 241000 €). Editing `data.sql` can break them.
