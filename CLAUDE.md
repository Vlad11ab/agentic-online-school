# online-school

API Spring Boot 4.1, Java 21, MySQL 8.4, Flyway. Pașii și „Gata când”: `online-school-docs/PLAN.md`, `FEATURES.md`.

## Comenzi și porturi

- `online-school-ops/`: `docker compose up -d --wait`, după ce `.env` e completat din `.env.example`.
- `online-school-api/`: `mvn verify` (cere Docker); `mvn spring-boot:run` cu `DB_PASSWORD` exportat. `mvn`, nu `mvnw`.
- Porturi: API 8090, MySQL 3307, Keycloak 8190 (F3a; de la O, nginx pe 8190), client 5175 (Playwright 5176), `ai` 8083 (F5), pgvector 5434 (F6).
- O singură stivă pornită odată: `docker compose down`, fără `-v`, înainte de alta.

## Cod

- Pachet pe feature, la plural: `ro.mycode.onlineschool.courses`, cu `controller`, `dto`, `exceptions`, `mapper`, `model`, `repository`, `service`. Ce e comun stă în `system`.
- Nume: `Course`, `CourseRequest` / `CourseResponse` (record-uri), `CourseRepository`, `CourseMapper` (final, metode statice), `CourseNotFoundException`, `CourseAlreadyExistsException`.
- Servicii separate pe scriere și citire, interfață + `Impl`: `CourseCommandService` (`@Transactional`), `CourseQueryService` (`readOnly = true`).
- Lombok pe entități și `@RequiredArgsConstructor` pentru injectare; id `Long`, bani `BigDecimal` / `DECIMAL(10,2)`.
- Codul urmează `openapi.yaml`, nu invers. `POST` → 201 + `Location`; `DELETE` → `void`, 204. Filtrarea, sortarea și paginarea se fac în bază.
- Erori `ProblemDetail`, în engleză: 400 cu `errors` pe câmp, 404, 409. Excepțiile extind `NotFoundException` / `ConflictException` din `system/exceptions`.
- Fără comentarii, în afară de `// Arrange`, `// Act`, `// Assert` în teste. Secretele doar din variabile de mediu; `.env` nu se comite.

## Baza și testele

- Schema doar prin Flyway (`ddl-auto: validate`): `V1__create_courses.sql`, numerotarea din `STRUCTURA_BD.md`, constrângeri `pk_courses`, `uk_courses_title`. O migrare aplicată nu se editează.
- La un pas cu migrare, API-ul trebuie să pornească și pe baza de dezvoltare; `mvn verify` pornește o bază goală.
- Trei niveluri: unit cu Mockito (`CourseCommandServiceTest`), `@WebMvcTest`, integrare `*IT` cu Testcontainers. Datele de test în `CourseFixtures`; metode ca `createThrowsWhenTitleIsTaken`.

## Git

- Conventional Commits în engleză, scope = feature-ul, un commit pe strat: `feat(courses): add courses migration, entity and repository`, apoi `feat(courses): add command and query services with unit tests`.
