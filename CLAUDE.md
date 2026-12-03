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

- Package-by-feature under `fr.prixpierre.api`: each feature (`annonce`, `baisse`, `secteur`, `agence`, `groupe`, `alerte`) holds its records, repository and controller together.
- **No JPA.** Persistence is plain SQL through Spring's `JdbcClient`, mapping rows straight into Java records with `.query(Annonce.class)` (snake_case columns map to camelCase record components). Repositories are `@Repository` classes, not Spring Data interfaces.
- **Database** is in-memory H2 (`application.properties`), rebuilt on every startup from `src/main/resources/schema.sql` then `data.sql` (`spring.sql.init.mode=always`). There are no migrations: schema changes go directly into `schema.sql`, and seed data into `data.sql`.
- Domain objects are Java records serialized as-is to JSON; record component names are the JSON contract the front's `Annonce` interface (`prixpierre-web/src/app/annonces/annonce.ts`) mirrors. Renaming a component breaks the front. Derived values such as `Annonce.prixAuM2()` are plain methods, not record components, so they are not in the JSON; the front recomputes price per m² itself.
- Errors: a missing resource throws `ResponseStatusException(HttpStatus.NOT_FOUND, ...)`, invalid input `BAD_REQUEST`; there is no global exception handler and no Bean Validation.
- **Today's date comes from the `Clock` bean** (`HorlogeConfig`, Europe/Paris). Never call `LocalDate.now()` without it: tests freeze it at 2026-12-03.
- **Alerte prix** (spec: "Fiche offre Alerte prix", plan in the project files `plans/plan-alerte-prix.md`):
  - `historique_prix` holds one row per displayed price, the first being the publication price. A price drop is a row strictly below the previous one (`BaisseRepository.BAISSES`, a SQL subquery with `LAG` reused by alert generation). Equal-price rows (republished listing, `PP-001928`) and future-dated rows (`PP-002749`, 2026-12-09) are ignored.
  - `agence` and `critere_alerte`: agencies and their criteria (postcode required; property type, surface range and max price optional). No authentication: the agency id is in the URL.
  - `groupe` and `attribution_secteur`: in a multi-site group or network, each postcode belongs to a single agency (decision of 2026-12-03, "option 1"), so a drop never alerts two agencies of the same group. An agency's first criterion on a free postcode claims it; a postcode owned by another agency of the group is refused with 409; deleting the last criterion releases it; `PUT /groupes/{id}/secteurs/{cp}` reassigns it and moves the criteria. Alert generation also filters on the attribution. Independent agencies (`groupe_id` NULL) are not limited.
  - `alerte`: one row per (agency, listing, change date), unique. `AlerteService.generer()` creates alerts for drops of the last `prixpierre.alertes.fenetre-jours` days, then emails them to agencies in `immediat` mode; agencies in `quotidien` mode get a daily digest at 7:00. Both run from `PlanificationAlertes` (`prixpierre.alertes.planification=false` disables it) and can be triggered with `POST /alertes/generer` and `POST /alertes/recapitulatif`.
  - Email goes through `JavaMailSender` only when `spring.mail.host` is set; otherwise `EnvoiAlertes` logs the message and still marks it sent.

## Tests

Integration tests annotated with `@TestApi` (`src/test/java/fr/prixpierre/api/TestApi.java`): `@SpringBootTest` + MockMvc against the real seeded H2 database, date frozen at 2026-12-03 10:00 Paris, scheduling off, `JavaMailSender` mocked, and each test rolled back (`@Transactional`). Use `@TestApi` on every test class: a second Spring context would re-run `schema.sql` on the same named in-memory database and fail with "Table already exists". Tests assert on actual seed values (40 listings, 21 price drops, 5 agencies, 1 group, 4 alerts generated over 90 days), so editing `data.sql` can break them.
