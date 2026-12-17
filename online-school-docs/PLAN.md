# online-school — planul

Școală online: cursuri ținute de profesori, la care cursanții se înscriu pe locuri limitate. Același schelet ca `online-shop`, cu conturile în API (token JWT propriu, ca în istoricul modelului înainte de Keycloak) și trei diferențe: trei roluri, profesorul scrie doar la cursurile lui, iar la înregistrare contul își alege rolul (`STUDENT` sau `TEACHER`); `ADMIN` e creat doar la pornire.

Cursul e „AI toolkit — Java”: citești un tipar în modelul terminat (`../agentic-online-shop/`) și îl aplici în `online-school`, apoi în `online-library`. Fiecare pas: întâi în `online-school` (al doilea exemplu, după model) → apoi în `online-library` la același pas (dovada că tiparul e general) → abia apoi pasul următor.

## Foldere

| Folder | Ce e | Port | Apare la |
|---|---|---|---|
| `online-school-api/` | Spring Boot 4.1, Java 21, MySQL, Flyway; de la F3a conturi proprii (`users`), login cu token JWT semnat de API (`jjwt`) | 8090 | F1 |
| `online-school-ai/` | Spring AI: server MCP, asistent RAG; nu intră în cursul tău (F5–F6) | 8083 | F5 |
| `online-school-client/` | doar `docker-compose.yaml` (MySQL + API în container); fără aplicație client, U-a și U-b nu intră în cursul tău | — | — |
| `online-school-ops/` | `docker-compose.yaml` (compose-ul de server), `.env.example`; `nginx/templates/` (`default.conf.template`, `backend.conf.template`) (O); `probe-mcp.sh` (F5, nu intră în cursul tău) | intrarea nginx 8190 (MySQL local: 3307, din `online-school-api/docker-compose.yaml`) | O |
| `online-school-docs/` | planul, features, contractul API, structura bazei, documentele asistentului | — | — |

Evoluția compose-ului:

| Moment | `online-school-api/docker-compose.yaml` (local; îl scrii la pasul `compose-local` din `PASI.md`) | `online-school-client/docker-compose.yaml` (local) | `online-school-ops/docker-compose.yaml` (server) |
|---|---|---|---|
| până la O | `mysql` pe `127.0.0.1:3307`, pentru `mvn spring-boot:run` | `mysql` + `api` (`build: ../online-school-api`) pe `127.0.0.1:8090` (API în container, fără client) | `mysql`, fără porturi publicate |
| O | la fel | la fel | stiva: `mysql`, `api` cu `build:`, `nginx` pe 8190 (singurul port publicat) |
| CI | workflow GitHub Actions: `mvn test` pe fiecare pull request spre `main`, în `online-school-api` | — | GitHub Actions |
| F5 (nu intră în cursul tău) | la fel | la fel | + `ai` cu `build:` |
| F6 (nu intră în cursul tău) | + `pgvector` | + `pgvector` | + `pgvector` |

## Documentele

| Fișier | La ce folosește |
|---|---|
| `FEATURES.md` | ce construiești la fiecare pas: tiparul din model, migrări, rute, reguli, „Gata când” |
| `api-contract.md` | rutele, codurile, rolurile, permisiunile, autorizarea MCP, pe scurt |
| `openapi.yaml` | contractul complet, de la care pornește orice endpoint |
| `STRUCTURA_BD.md` | tabelele și migrarea în care apare fiecare |
| `knowledge/` | documentele școlii, pentru asistentul din F6 |

Uneltele Claude Code (hooks, skills, agenți, workflows, plugin) le construiești după fișele din `agentic-docs`, nu din acest document.

## Ordinea

Aceeași în `online-school` și în `online-library`, cu aceleași nume de pași. Un pas se închide doar cu „Gata când” verificat prin rulare.

| Pas | Ce construiești | Tipar din model (`online-shop-docs/FEATURES.md`) | NEW |
|---|---|---|---|
| F1 | `Course` CRUD | F1 | — |
| F2 | `Teacher` + căutare paginată | F2 | — |
| F3a | conturi în API: `users` (`V2`), register (`STUDENT` / `TEACHER`) și login cu token JWT (`jjwt`, HS256), BCrypt, filtrul JWT, permisiuni deduse din rol, `ADMIN` creat la pornire, `GET /api/users/me`, 401 / 403 ca `ProblemDetail`; testele de scriere din F1 trec pe token | drumul `jjwt` din model: `deff11d`, `6834631`, `6a006ae`, `74f6ad7` | — (JWT din lecția de Spring Security) |
| F3b | „doar cursurile mele”: `V4`, profesorul legat pe `sub` la prima cerere pe o rută care are nevoie de fișă (`/users/me` nu leagă), regula de proprietar pe `PUT`, `GET /api/teaching/courses` | F4 din model („ale mele”, 404 pe resursa altuia) + `users/model/CurrentUser` | resursă legată de contul din token (proprietar) |
| F4 | înscrieri: locuri, tranzacție, 409, `/api/teaching/*`, `/api/admin/*`, migrările `V5` și `V6`; handlerul generic 500 | F4 | — (+ handlerul 500) |
| U-a | nu intră în cursul tău: clientul (schelet, login, catalog) | — | — |
| U-b | nu intră în cursul tău: ecranele clientului | — | — |
| O | stiva în compose: `api` și `client` cu `build:`, nginx ca intrare unică pe 8190; compose-ul de server din `online-school-ops` | „Ops” | — |
| F5 | nu intră în cursul tău: `online-school-ai`, server MCP | — | — |
| F6 | nu intră în cursul tău: asistent RAG pe `online-school-ai` | — | — |

Ordinea ta, ca în `PASI.md` din `agentic-docs`: F1 → F3a → O → CI → F2 → F3b → F4; migrările sunt numerotate pe ordinea asta (`STRUCTURA_BD.md`). F5–F6 și U-a–U-b nu intră în cursul tău.

## Rămân doar de citit în model

Nu se construiesc în `online-school`.

| Ce | De ce nu |
|---|---|
| Swagger protejat prin `oauth2-proxy` | nu aduce nimic nou pentru proiect; `openapi.yaml` se citește direct din fișier; aici `/swagger-ui/**` și `/v3/api-docs/**` rămân publice |
| monitorizarea (Prometheus, Grafana, Tempo, Loki) | ține de traseul proiectului final |
| serverul cu HTTPS (certificate) | deploy-ul are lecția lui |
| al doilea și al treilea client | un singur client e destul |
| imaginile în Docker Hub | compose-ul tău construiește local; publicarea ține de model |
| suita e2e `online-shop-e2e/` | se citește, nu se construiește |
| descoperirea OAuth pentru MCP (`/.well-known/…`, login din Claude Code prin browser) | tokenul pus în antet ajunge pentru „Gata când”; descoperirea cere în plus un client MCP public |

## Reguli

- Contractul din `openapi.yaml` nu se schimbă ca să se potrivească codului; codul se potrivește contractului.
- Schema doar prin Flyway (`ddl-auto: validate`); o migrare aplicată nu se editează, se adaugă alta. Numerotarea e în `STRUCTURA_BD.md`.
- **Pornirea API-ului pe baza de dezvoltare face parte din „Gata când”**, la fiecare pas cu migrare, nu doar `mvn test`. Testele pornesc mereu o bază goală și nu prind o migrare care pică peste date. Capcana din F2: `V3` adaugă `teacher_id BIGINT NOT NULL` peste `courses`; pe o bază cu cursuri `mvn test` era verde, dar API-ul nu pornea (Flyway marca `V3` cu `success = 0`, iar `teachers` rămânea creat, fiindcă MySQL nu are DDL tranzacțional). `V3__create_teachers.sql` scrisă așa (coloană `NOT NULL` și cheie străină într-un singur pas, fără completare) nu pornește peste cursuri existente; la F2 baza de dezvoltare se resetează. Regula pentru migrările viitoare: o coloană obligatorie pe un tabel cu rânduri se scrie în trei pași (coloană nulabilă → completare → `NOT NULL`); de exemplu, pentru `courses.teacher_id`: `ADD COLUMN teacher_id BIGINT NULL`, `UPDATE courses SET teacher_id = <id-profesor-gazdă>`, `MODIFY teacher_id BIGINT NOT NULL`, apoi cheia străină. Verifici cu datele de probă din pașii de dinainte încă în bază, nu cu baza resetată.
- **Local:** `docker compose up -d --wait` în `online-school-api` (doar MySQL pe `127.0.0.1:3307`), apoi `mvn spring-boot:run`; pentru API-ul în container (fără client), `docker compose up -d --build --wait` în `online-school-client`. **Pe server:** doar `online-school-ops/docker-compose.yaml`. Înainte să pornești stiva celuilalt proiect, `docker compose down` (fără `-v`, ca să-ți păstrezi datele).
- MySQL fixează parolele la prima pornire (crearea volumului): completezi `.env` ÎNAINTE de primul `docker compose up`; dacă ai greșit, `docker compose down -v` în `online-school-api` și iei de la capăt.
- Secretele (`JWT_SECRET`, `ADMIN_PASSWORD`, `ANTHROPIC_API_KEY`, parolele bazelor) doar din variabile de mediu, fără valori implicite în `application.yaml`; `.env` nu se comite. Valorile pentru teste stau în `src/test/resources`.
- Conturile stau în API (de la F3a): cursanții și profesorii se înregistrează (`POST /api/auth/register`, cu rolul `STUDENT` sau `TEACHER`), adminul e creat la pornire din `ADMIN_EMAIL` / `ADMIN_PASSWORD`. Parola doar ca hash BCrypt.
- Permisiunile se deduc din rolul din token, în cod, și nu se moștenesc între roluri: adminul nu primește permisiunile cursantului. Doar adminul creează și șterge cursuri.
- Teste: unit cu Mockito și MockMvc standalone (`MockMvcBuilders.standaloneSetup`), rulate cu `mvn test`; fără bază de date în teste. Permisiunile se verifică prin comenzi `curl` pe API-ul pornit (401 fără token, 403 cu rol greșit, 200 / 201 cu token bun); detalii în `FEATURES.md`, F3a.
- `delete` întoarce `void` cu 204; mapper static; id `Long`.
- Mesajele de eroare ale API-ului în engleză, ca `ProblemDetail`; la 500, fără mesajul excepției.
- Până la O adresele din „Gata când” sunt pe `http://localhost:8090`; de la O pe intrarea nginx, `http://localhost:8190`.
- F5, F6, U-a și U-b nu intră în cursul tău: rămân în fișiere ca să nu se renumeroteze pașii.
- Fără comentarii în cod, cu excepția Arrange / Act / Assert în teste.
- `mvn`, nu `mvnw`.
- Commit-uri în engleză, Conventional Commits cu scope-ul feature-ului (`feat(enrollments): …`).
