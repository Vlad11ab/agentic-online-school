# online-school — features

Rutele și formele exacte ale API-ului sunt în `openapi.yaml`; rutele serviciului `online-school-ai` (`/api/assistant/*`, `/mcp`) sunt doar în `api-contract.md`. Aici sunt, pe pas: ce construiești, tiparul din model de citit, migrările, rutele, regulile și „Gata când”.

Fiecare pas are aceeași formă:

| Câmp | Ce spune |
|---|---|
| Construiești | rezultatul pasului |
| Tipar din model | secțiunea din `agentic-online-shop/online-shop-docs/FEATURES.md` (și fișierele din `agentic-online-shop/`) de citit înainte |
| NEW | cel mult o noțiune nouă; `—` dacă nu e niciuna |
| Migrări | fișierele Flyway; numerotarea în `STRUCTURA_BD.md` |
| Rute | ce apare în `api-contract.md` |

Ordinea e în `PLAN.md`. Un pas e gata doar cu „Gata când” rulat și `mvn test` verde (în `online-school-api`; de la F5 și în `online-school-ai`). La un pas cu migrare, „Gata când” înseamnă și API-ul pornit pe baza de dezvoltare, cu datele de probă de până atunci în ea.

## „Gata când”: setup comun

„Gata când” = comenzi cu rezultatul așteptat, rulate pe sistemul pornit (nu doar `mvn test`). Adresele și prescurtările:

```bash
API=${API:-http://localhost:8090}
J='Content-Type: application/json'
code() { curl -s -o /dev/null -w '%{http_code}\n' "$@"; }
H() { printf 'Authorization: Bearer %s' "$1"; }
token() { curl -s -X POST $API/api/auth/login -H "$J" -d "{\"email\":\"$1\",\"password\":\"$2\"}" | jq -r .accessToken; }
```

- `API` este `http://localhost:8090` până la O și `http://localhost:8190` de la O încolo (nginx). `code` afișează doar codul HTTP, `H` dă antetul `Authorization`, `token` face login în API și întoarce `accessToken`. Porturile pot fi ocupate: cu `export API=http://localhost:<alt-port>` înainte de bloc, rămâne valoarea ta.
- Id-ul unui cont: `SUB=$(curl -s $API/api/users/me -H "$(H $TOKEN)" | jq -r .id)` (id-ul din tabela `users`, același cu `sub` din token). Îl folosești unde „Gata când” compară id-ul contului (`account_id`, `student_id`).
- Local: `docker compose up -d --wait` în `online-school-api/` (doar MySQL), apoi `mvn spring-boot:run`; tot acolo rulezi `docker compose exec mysql …` și `docker compose down -v` (resetarea bazei). Pentru API-ul în container: `docker compose up -d --build --wait` în `online-school-client/` (MySQL + API pe `127.0.0.1:8090`; fără aplicație client, nu faci interfață). Compose-ul de server e în `online-school-ops/` (de la O). `mvn`, în `online-school-api` și `online-school-ai`.
- Compose-ul din `online-school-api` (îl scrii la pasul `compose-local` din `PASI.md`) nu cere `.env` (are valori implicite doar pentru baza locală). La `mvn spring-boot:run` exporți `DB_PASSWORD=school` (aceeași valoare ca în `online-school-api/docker-compose.yaml`; `DB_USERNAME` își păstrează valoarea implicită), iar de la F3a și `JWT_SECRET` (cel puțin 32 de caractere), `ADMIN_EMAIL` și `ADMIN_PASSWORD`, citite în `application.yaml` din cheile `app.jwt.secret`, `app.admin.email`, `app.admin.password` (`app.jwt.secret: ${JWT_SECRET}` etc., fără valoare implicită) (contul `ADMIN` creat la pornire; în exemple `ADMIN_EMAIL=admin@school.test`). Niciuna nu are valoare implicită în `application.yaml`. `DB_URL` (`jdbc:mysql://localhost:<port>/online_school`) și `PORT` le pasezi doar dacă porturile implicite sunt ocupate.
- Până la F3a API-ul nu cere token: comenzile de la F1–F2 nu au `-H "$(H …)"`. De la F3a scrierile (`POST`, `PUT`, `DELETE` pe cursuri și profesori, deci și comenzile din „Gata când” ale F1–F2) se rulează cu `-H "$(H $ADMIN)"`; `GET`-urile publice rămân fără token.
- De la F3a, conturile de test: adminul e contul creat la pornire (`ADMIN_EMAIL` / `ADMIN_PASSWORD`); profesorii și cursanții se înregistrează prin API, cu rolul lor. Parola lor o ții în `PW` (cel puțin 8 caractere). Tokenul expiră în 15 minute; la 401 îl iei din nou cu `token`.

```bash
reg() { curl -s -o /dev/null -w '%{http_code}\n' -X POST $API/api/auth/register -H "$J" -d "{\"email\":\"$1\",\"password\":\"$PW\",\"fullName\":\"$2\",\"role\":\"$3\"}"; }
reg prof@school.test "Prof Unu" TEACHER; reg prof2@school.test "Prof Doi" TEACHER; reg loner@school.test "Prof Singur" TEACHER
reg student@school.test "Cursant Unu" STUDENT; reg student2@school.test "Cursant Doi" STUDENT
ADMIN=$(token $ADMIN_EMAIL $ADMIN_PASSWORD); TEACHER=$(token prof@school.test $PW); STUDENT=$(token student@school.test $PW); LONER=$(token loner@school.test $PW)
```

La a doua rulare, `reg` dă `409` (contul există), iar tokenurile se iau la fel.

| Cont de test | Rol | Cum apare |
|---|---|---|
| `$ADMIN_EMAIL` (`admin@school.test`) | `ADMIN` | creat la pornirea API-ului; `ADMIN=$(token $ADMIN_EMAIL $ADMIN_PASSWORD)` |
| `prof@school.test` | `TEACHER` | `reg`; emailul = al unei fișe `Teacher` create cu `POST /api/teachers` (vezi comanda de sub tabel) |
| `prof2@school.test` | `TEACHER` | idem, altă fișă |
| `loner@school.test` | `TEACHER` | `reg`, fără fișă |
| `student@school.test`, `student2@school.test` | `STUDENT` | `reg` |

Fișele profesorilor se creează o dată, după ce există `ADMIN` și `Teacher` (de la F2; legarea lor de conturi e la F3b). Creezi, apoi citești id-ul după email (la a doua rulare creația dă 409, ignorat, iar id-ul se citește la fel):

```bash
tid() { curl -s $API/api/teachers | jq ".[] | select(.email==\"$1\") | .id"; }
curl -s -o /dev/null -X POST $API/api/teachers -H "$J" -H "$(H $ADMIN)" -d '{"fullName":"Prof Unu","email":"prof@school.test"}'
curl -s -o /dev/null -X POST $API/api/teachers -H "$J" -H "$(H $ADMIN)" -d '{"fullName":"Prof Doi","email":"prof2@school.test"}'
TID=$(tid prof@school.test); TID2=$(tid prof2@school.test)
```

F5, F6, U-a și U-b nu intră în cursul tău: rămân în fișier ca să nu se renumeroteze pașii și să rămână la fel în toate proiectele.

## F1 — `Course` CRUD

| | |
|---|---|
| Construiești | `Course` de la migrare la testele de integrare |
| Tipar din model | F1 |
| NEW | — |
| Migrări | `V1__create_courses.sql` |
| Rute | `GET /api/courses`, `GET /api/courses/{id}`, `POST /api/courses`, `PUT /api/courses/{id}`, `DELETE /api/courses/{id}` |

`Course`: `title` (unic, maximum 120), `description`, `price`, `capacity` (numărul de locuri, minimum 1), `createdAt`.

- Titlu deja folosit → 409. Curs inexistent → 404. Corp invalid → 400 cu `errors` pe câmp. `DELETE` → 204.
- `availableSeats` din răspuns este egal cu `capacity` până la F4.
- `teacherId` din cerere și `teacher` din răspuns apar la F2; lista devine paginată tot la F2.

Gata când (corpul din comenzi: `C='{"title":"Java F1","description":"d","price":100,"capacity":5}'`; după F2, corpul are și `teacherId`, altfel `POST` dă 400):

- `curl -si -X POST $API/api/courses -H "$J" -d "$C" | grep -iE '^(HTTP|location)'` → `201` și `location: /api/courses/<id>`;
- același `POST` a doua oară → `409`, `detail`: `Course with title 'Java F1' already exists`;
- `curl -s -X POST $API/api/courses -H "$J" -d '{"title":"x","price":1,"capacity":0}' | jq -r .errors.capacity` → un mesaj (400);
- `code $API/api/courses/999999` → `404`;
- `code -X DELETE $API/api/courses/<id>` → `204`;
- API pornit pe baza de dezvoltare (`mvn spring-boot:run`), apoi `code $API/actuator/health` → `200`;
- `mvn test` → verde, teste unit (Mockito) și MockMvc standalone.

## CI — `mvn test` și `docker build` pe GitHub Actions

| | |
|---|---|
| Construiești | un workflow GitHub Actions cu două joburi, `test` (`mvn test`) și `build` (`docker build` pe `online-school-api`), la `pull_request` spre `main` și la `push` pe `main` |
| Tipar din model | — (workflow-ul îl scrii prin unealta din fișa de CI din `agentic-docs`) |
| NEW | GitHub Actions |
| Migrări | — |
| Rute | — |

- `.github/workflows/ci.yaml` în rădăcina repo-ului: `on: pull_request` (țintă `main`) și `push` (pe `main`); jobul `test`: Java 21, `mvn test` cu `working-directory: online-school-api`; jobul `build`: `docker build online-school-api` (după `test`). Fără baze de date și fără secrete. Local verifici fișierul cu `actionlint` (`brew install actionlint`).

Gata când:

- `actionlint` pe `.github/workflows/ci.yaml` → fără erori;
- un pull request cu un test stricat intenționat → jobul `test` roșu pe PR (`gh pr checks`); testul reparat → `test` și `build` verzi;
- `mvn test` local verde înainte de push.

## F2 — `Teacher` + căutare paginată

| | |
|---|---|
| Construiești | `Teacher`, relația cu `Course`, `GET /api/courses` paginat cu filtre |
| Tipar din model | F2 |
| NEW | — |
| Migrări | `V3__create_teachers.sql` (`teachers` + `courses.teacher_id`) |
| Rute | `GET /api/teachers`, `GET /api/teachers/{id}`, `POST`, `PUT /{id}`, `DELETE /{id}` pe `/api/teachers`; `GET /api/courses` paginat |

`Teacher`: `fullName`, `email` (unic). Fiecare curs are un profesor.

- Lista de profesori e sortată după nume. Email deja folosit → 409. `DELETE` pe un profesor care are cursuri → 409.
- `CourseRequest` primește `teacherId`; profesor inexistent → 404.
- `GET /api/courses` devine paginat: `teacherId`, `search` (în titlu, fără diferență de majuscule), `page`, `size` (implicit 12, maximum 50), `sort` (`title`, `price`, `createdAt`), `direction`. Filtrarea, sortarea și paginarea se fac în bază, nu în Java: query methods derivate din numele metodei (de exemplu `findByTeacherIdAndTitleContainingIgnoreCase`, plus variantele fără `teacherId` sau fără `search`) cu `Pageable`; parametri invalizi → 400.
- `V3` (`V3__create_teachers.sql`) creează `teachers` și adaugă pe `courses` coloana `teacher_id BIGINT NOT NULL` cu cheie străină, într-un singur pas, fără completare: pe o bază în care `courses` are deja rânduri nu pornește (Flyway o marchează cu `success = 0`, iar `teachers` rămâne creat; capcana din `PLAN.md`). La F2 cursurile de probă din F1 nu se păstrează: resetezi baza de dezvoltare (în `online-school-api`: `docker compose down -v`, apoi `docker compose up -d --wait`) înainte să pornești API-ul; abia de la F2 încolo baza are cursuri cu profesor.

Gata când:

- `curl -s "$API/api/courses?search=java&size=5" | jq '[(.content|length) <= 5, ([.content[].title|ascii_downcase|contains("java")]|all)]'` → `[true,true]`;
- `code "$API/api/courses?size=51"` → `400`;
- `code -X DELETE $API/api/teachers/<id-cu-cursuri>` → `409`;
- `code -X POST $API/api/courses -H "$J" -d '{"title":"T","price":1,"capacity":1,"teacherId":999999}'` → `404`;
- după resetarea bazei (în `online-school-api`: `docker compose down -v && docker compose up -d --wait`), API-ul pornește și `docker compose exec mysql sh -c 'mysql -uroot -p"$MYSQL_ROOT_PASSWORD" online_school -e "select version, success from flyway_schema_history"'` → `V1`, `V2` și `V3` cu `success = 1`; apoi refaci conturile (`reg`), profesorii și cursurile de probă (cu `teacherId`);
- `mvn test` → verde.

## F3a — conturi și token JWT propriu

| | |
|---|---|
| Construiești | tabela `users`, înregistrare și login cu token JWT semnat de API (`jjwt`, HS256), parola cu BCrypt, filtrul care citește tokenul, permisiuni deduse din rol, adminul creat la pornire, `GET /api/users/me`, 401 și 403 ca `ProblemDetail`; testele de scriere din F1 trec pe token |
| Tipar din model | drumul cu `jjwt` din istoricul modelului: `deff11d` (users, roluri, permisiuni, `/me`), `6834631` (filtrul JWT, config stateless, 401 / 403, admin seeder), `6a006ae` (register și login), `74f6ad7` (teste pornite de la login real). Fără CORS (nu ai client). Modelul a trecut apoi pe Keycloak (`1ca15cc`): partea aceea nu o urmezi |
| NEW | — (JWT cu `jjwt` și BCrypt, din lecția de Spring Security) |
| Migrări | `V2__create_users.sql` |
| Rute | `POST /api/auth/register`, `POST /api/auth/login`, `GET /api/users/me` |

| Rol | Cine | Cum apare contul | Permisiuni în API |
|---|---|---|---|
| `STUDENT` | cursant | `POST /api/auth/register` cu `"role":"STUDENT"` | `ENROLLMENT_CREATE`, `ENROLLMENT_READ_OWN` |
| `TEACHER` | profesor | `POST /api/auth/register` cu `"role":"TEACHER"` | `COURSE_WRITE_OWN`, `ENROLLMENT_READ_TEACHING`, `ENROLLMENT_COMPLETE_TEACHING` |
| `ADMIN` | administratorul școlii | la pornirea API-ului, din `ADMIN_EMAIL` / `ADMIN_PASSWORD`, dacă emailul nu există deja | `COURSE_WRITE`, `TEACHER_WRITE`, `ENROLLMENT_READ_ALL` |

- **`users`** (`V2`, coloanele în `STRUCTURA_BD.md`): email unic (salvat cu litere mici), `password_hash` (BCrypt; parola nu se salvează și nu apare în răspunsuri sau în log), `full_name`, `role`, `created_at`.
- **Înregistrarea:** `{email, password, fullName, role}` → 201 `UserResponse`. `role` e `STUDENT` sau `TEACHER`; `ADMIN` sau lipsă → 400. Email deja folosit (fără diferență de majuscule) → 409 `Email '…' is already registered`; email invalid, parolă sub 8 caractere, nume gol → 400 cu `errors`.
- **Login:** `{email, password}` → 200 `TokenResponse` `{accessToken, tokenType: "Bearer", expiresIn: 900}`. Email inexistent și parolă greșită → același 401, `detail` `Invalid email or password`.
- **Tokenul:** HS256, semnat cu `app.jwt.secret` (din `JWT_SECRET`); expirarea se calculează din bean-ul `Clock` (`ClockConfig`, `Clock.systemUTC()`), injectat în `JwtService`, ca testele să-l poată fixa; claim-urile: `sub` = id-ul din `users`, `email`, `name`, `role`, `permissions` (lista din rol), `exp` = `iat` + 900 s. În teste, secretul vine din `src/test/resources`.
- **Filtrul** (`OncePerRequestFilter`, înaintea `UsernamePasswordAuthenticationFilter`; creat în `SecurityConfig`, nu `@Component`, ca în model, ca să poată fi construit și testat separat): citește `Authorization: Bearer …`, verifică semnătura și expirarea, face autoritățile din `permissions`, fără prefix; principalul e `sub`. Pe un token invalid sau expirat nu aruncă: cererea merge mai departe neautentificată (rută publică → 200, rută protejată → 401).
- **Config:** stateless, CSRF oprit, `@EnableMethodSecurity`. Scrierile se protejează cu `@PreAuthorize("hasAuthority('<PERMISIUNE>')")` pe metodele controllerului, ca în `ProductController`; `SecurityConfig` doar deschide ce e public. Fiecare șir din `hasAuthority` există în enum-ul `Permission`; permisiunile nu se moștenesc între roluri.
- **Public:** `POST /api/auth/register`, `POST /api/auth/login`, `GET` pe cursuri și profesori, `/actuator/health/**`, `/swagger-ui/**`, `/v3/api-docs/**`, `/error`. Orice altă rută cere token.
- Scrierea: `POST`, `PUT` și `DELETE` pe cursuri și orice scriere pe profesori → doar `ADMIN`; alt rol → 403 (`PUT` pe cursurile lui se deschide profesorului la F3b).
- **Adminul la pornire:** un `ApplicationRunner` îl creează din `ADMIN_EMAIL` / `ADMIN_PASSWORD`, doar dacă emailul nu există; a doua pornire nu dublează contul.
- `GET /api/users/me` → `id`, `email`, `fullName`, `roles` (`["<rolul>"]`), `authorities` (permisiunile rolului).
- 401 și 403 vin ca `ProblemDetail` din `AuthenticationEntryPoint` și `AccessDeniedHandler` (pachetul `ro.mycode.onlineschool.security`); handlerul generic 500 vine la F4.
- **Dependențe** (`online-school-api/pom.xml`, ca în `online-shop-api/pom.xml` la `deff11d`): `spring-boot-starter-security`, `io.jsonwebtoken:jjwt-api`, `jjwt-impl` și `jjwt-gson` (`runtime`), toate `0.13.0`; la `test`, `spring-boot-starter-security-test`.
- **Teste** (unit cu Mockito + MockMvc standalone, rulate cu `mvn test`; fără bază de date în teste):
  - unit: `JwtService` (token valid, expirat, semnat cu altă cheie), serviciul de autentificare (email existent → 409, parolă greșită → 401, parola salvată e hash-ul), contul de administrator la pornire (creat o dată, nu dublat), rol → permisiuni;
  - MockMvc standalone (`MockMvcBuilders.standaloneSetup(controller)` cu `GlobalExceptionHandler`, serviciul mock-uit cu Mockito): `CourseControllerTest`, `AuthControllerTest`: coduri, corpuri, validare; permisiunile NU se verifică aici;
  - permisiunile se verifică prin comenzile `curl` din „Gata când” (401 fără token, 403 cu rol greșit, 200 / 201 cu token bun), pe API-ul pornit.

Gata când (setup-ul de sus: API pornit cu `JWT_SECRET`, `ADMIN_EMAIL`, `ADMIN_PASSWORD`, conturile create cu `reg`; `C='{"title":"Spring F3","description":"d","price":100,"capacity":5}'`):

- `reg student@school.test "Cursant Unu" STUDENT` → `201` (sau `409` la a doua rulare); `reg x@school.test "X" ADMIN` → `400`;
- `curl -s -X POST $API/api/auth/login -H "$J" -d '{"email":"student@school.test","password":"'$PW'"}' | jq -r '.accessToken[0:3], .expiresIn'` → `eyJ`, apoi `900`;
- login cu parolă greșită / cu email inexistent → `401` / `401`, același `detail`;
- `code $API/api/users/me` → `401`; cu `-H "$(H $STUDENT)"` → `200`;
- `curl -s $API/api/users/me -H "$(H $STUDENT)" | jq -c '.roles, (.authorities|sort)'` → `["STUDENT"]` și `["ENROLLMENT_CREATE","ENROLLMENT_READ_OWN"]`; cu `$TEACHER` → `["TEACHER"]` și `["COURSE_WRITE_OWN","ENROLLMENT_COMPLETE_TEACHING","ENROLLMENT_READ_TEACHING"]`; cu `$ADMIN` → `["ADMIN"]` și `["COURSE_WRITE","ENROLLMENT_READ_ALL","TEACHER_WRITE"]`; pe https://jwt.io, `permissions` din fiecare token = aceeași listă;
- `POST /api/courses -H "$J" -d "$C"` fără token / cu `$STUDENT` / cu `$TEACHER` / cu `$ADMIN` → `401` / `403` / `403` / `201`; 401 și 403 cu `Content-Type: application/problem+json`;
- `code -H "Authorization: Bearer abc" $API/api/courses` → `200` (pe ruta publică tokenul invalid se ignoră); `code -H "Authorization: Bearer abc" $API/api/users/me` → `401`;
- `code $API/v3/api-docs; code $API/swagger-ui/index.html` → `200` și `200`, fără token;
- API-ul oprit și pornit din nou, apoi `docker compose exec -T mysql sh -c 'mysql -uroot -p"$MYSQL_ROOT_PASSWORD" online_school -N -e "select count(*) from users where role=\"ADMIN\""'` → `1`;
- `grep -nE 'app\.(jwt\.secret|admin\.password)' online-school-api/src/main/resources/application.yaml` → doar forma `${VAR}`, fără valoare implicită; valorile de test stau în `src/test/resources/application.properties`;
- `mvn test` verde;
- API-ul pornește pe baza de dezvoltare: V1 și V2 cu `success = 1`.

## F3b — „doar cursurile mele”

| | |
|---|---|
| Construiești | `V4`, profesorul legat de contul din token pe `sub`, regula de proprietar pe `PUT /api/courses/{id}`, `GET /api/teaching/courses` |
| Tipar din model | F4 din model: comenzile legate de contul din token („ale mele”, 404 pe resursa altuia), cu `users/model/CurrentUser` |
| NEW | resursă legată de contul din token (proprietar) |
| Migrări | `V4__add_teacher_account.sql`: `teachers.account_id BIGINT NULL UNIQUE`, FK → `users.id` (nulabilă, deci pornește peste rânduri) |
| Rute | `GET /api/teaching/courses`; `PUT /api/courses/{id}` se deschide și profesorului, doar pe cursurile lui |

> **Nou față de model:** profesorul scrie doar pe cursurile lui.

- **Legătura profesor ↔ cont, pe `sub`:** adminul creează fișa (F2), iar profesorul își face contul cu același email și rolul `TEACHER` (`POST /api/auth/register`). Legarea se face la prima cerere a profesorului pe o rută care are nevoie de fișă (`PUT /api/courses/{id}` ca `TEACHER`, `GET /api/teaching/courses`); `GET /api/users/me` nu leagă. API-ul caută fișa cu `account_id` = `sub`; dacă nu există, ia fișa cu `email` egal cu cel din token (comparația ignoră majusculele; API-ul salvează emailul contului cu litere mici) și `account_id` gol și îi scrie `sub`. De atunci legătura nu mai depinde de email.
- Un cont `TEACHER` fără fișă nu are niciun curs al lui: 403 la scriere, pagină goală la `GET /api/teaching/courses`.
- Scrierea pe curs: `PUT /api/courses/{id}` → `ADMIN` pe orice curs; `TEACHER` doar pe cursurile lui și fără să schimbe `teacherId`; altfel 403. La `PUT` pe un curs inexistent: 404, înaintea lui 403. `POST` și `DELETE` pe cursuri rămân doar `ADMIN`.
- `GET /api/teaching/courses` (`COURSE_WRITE_OWN`): cursurile profesorului din token, cu aceiași parametri ca lista publică, fără `teacherId` (dacă îl trimiți în query, e ignorat); din ea se face „Cursurile mele”.
- La rulările cu `curl`: conturile profesorilor (register cu `TEACHER`) au emailurile fișelor `Teacher` create, altfel legarea nu găsește fișa și scrierea dă 403; în plus `prof3@school.test` (`TEACHER`), pentru verificarea cu majuscule.
- **Test unit în serviciul de legare (emailul cu majuscule):** fișa cu email `Prof3@School.Test` și contul `prof3@school.test` → fișa se leagă (comparația ignoră majusculele). Pe API-ul pornit: `POST /api/teachers` cu `{"fullName":"Prof Trei","email":"Prof3@School.Test"}` → `201`; un curs pe el; cu tokenul lui `prof3@school.test`, `GET /api/teaching/courses` → `totalElements` `1`.

Gata când (`ADMIN`, `TEACHER` = tokenul lui `prof@school.test`, `STUDENT`, `LONER` luate cu `token`; `TID` și `TID2` = id-urile fișelor lui `prof@school.test` și `prof2@school.test`, din setup; `C='{"title":"Spring F3","description":"d","price":100,"capacity":5,"teacherId":'$TID'}'`):

- `P2=$(token prof2@school.test $PW); curl -s -o /dev/null $API/api/users/me -H "$(H $P2)"`, apoi `select email, account_id from teachers` (comanda `docker compose exec mysql …` de mai jos) → `account_id` gol la `prof2@school.test`: `GET /api/users/me` nu leagă profesorul;
- `PUT /api/courses/<id-curs-al-lui-prof>` cu `$TEACHER` și același `teacherId` → `200`;
- același `PUT` pe cursul altui profesor / cu alt `teacherId` → `403` / `403`; `PUT /api/courses/999999` cu `$TEACHER` → `404`;
- `SUB=$(curl -s $API/api/users/me -H "$(H $TEACHER)" | jq -r .id)`, apoi `docker compose exec mysql sh -c 'mysql -uroot -p"$MYSQL_ROOT_PASSWORD" online_school -e "select email, account_id from teachers"'` → la `prof@school.test`, `account_id` = `$SUB`;
- `docker compose exec mysql sh -c 'mysql -uroot -p"$MYSQL_ROOT_PASSWORD" online_school -e "update teachers set email=\"schimbat@school.test\" where email=\"prof@school.test\""'`, apoi același `PUT` cu `$TEACHER` → tot `200`;
- `curl -s "$API/api/teaching/courses" -H "$(H $TEACHER)" | jq '[.content[].teacher.id] | unique'` → `[<TID>]`; același rezultat cu `?teacherId=<TID2>` (parametrul e ignorat);
- `GET /api/teaching/courses` cu `$LONER` / cu `$STUDENT` → `200` cu `totalElements: 0` / `403`;
- API pornit pe baza de dezvoltare, cu datele F1–F3a în ea → pornește; `V4` cu `success = 1`;

## F4 — înscrieri

| | |
|---|---|
| Construiești | `Enrollment`, locuri limitate într-o tranzacție, rutele cursantului, ale profesorului și ale adminului, catalogul de pornire; handlerul generic 500 |
| Tipar din model | F4 (coș și comenzi): plasarea comenzii într-o tranzacție, cu blocare pessimistă pe rândul produsului; aici, locurile cursului |
| NEW | — (handlerul 500 e din model, nu o noțiune nouă) |
| Migrări | `V5__create_enrollments.sql`, `V6__seed_catalog.sql` |
| Rute | `POST /api/enrollments`, `GET /api/enrollments`, `GET /api/enrollments/{id}`, `PATCH /api/enrollments/{id}/cancel`; `GET /api/teaching/enrollments`, `PATCH /api/teaching/enrollments/{id}/complete`; `GET /api/admin/enrollments` |

`Enrollment`: cursantul (din token: `sub` = id-ul din `users`, email, nume), cursul, `status` (`ACTIVE`, `COMPLETED`, `CANCELLED`), `pricePaid` (prețul cursului din momentul înscrierii), `createdAt`.

- `POST /api/enrollments` cu `{courseId}`, într-o singură tranzacție, cu blocare pessimistă pe rândul cursului. Locurile ocupate = înscrierile `ACTIVE`.
  - curs fără locuri libere → 409 `Course '…' is full`;
  - cursantul are deja o înscriere `ACTIVE` la acel curs → 409;
  - curs inexistent → 404.
- `GET /api/enrollments` → ale mele, cele mai noi primele. `GET /api/enrollments/{id}` → 404 dacă nu e a mea.
- `PATCH /api/enrollments/{id}/cancel` → cursantul își anulează înscrierea; 404 dacă nu e a lui, 409 dacă nu e `ACTIVE`.
- Profesor: `GET /api/teaching/enrollments` (paginat, filtre `courseId`, `status`) → doar înscrierile la cursurile lui; `PATCH …/{id}/complete` → `ACTIVE → COMPLETED`; 404 dacă înscrierea nu e la un curs al lui, 409 dacă nu e `ACTIVE`.
- Admin: `GET /api/admin/enrollments` (paginat, filtru `status`).
- Tranziții: `ACTIVE → COMPLETED`, `ACTIVE → CANCELLED`. Orice altceva → 409. Anularea eliberează locul.
- `availableSeats` = `capacity` − înscrierile `ACTIVE`.
- `DELETE` pe un curs care are înscrieri → 409. `PUT` cu `capacity` sub numărul de înscrieri `ACTIVE` → 409.
- `V6` (4 profesori, 12 cursuri) se aplică și peste baza de dezvoltare, unde există deja profesori și cursuri din probele F1–F3b: `email` și `title` sunt unice, deci inserările sar peste ce există (`INSERT IGNORE` sau `WHERE NOT EXISTS`), iar cursurile își iau `teacher_id` prin email, nu prin id fix. Profesorii din seed au `account_id` gol.

- **`GlobalExceptionHandler`** (`ro.mycode.onlineschool.system`): adaugi explicit două handlere. (1) `@ExceptionHandler(Exception.class)` → `ProblemDetail` 500 cu `detail` fix `Unexpected server error`, fără mesajul excepției; eroarea se loghează cu `log.error` (metodă, cale, excepție). (2) `@ExceptionHandler({AccessDeniedException.class, AuthenticationException.class})` care doar re-aruncă excepția: re-arunci `AccessDeniedException`, altfel 403 de la `@PreAuthorize` (F3a) devine 500. Test unitar `GlobalExceptionHandlerTest` (MockMvc standalone cu `GlobalExceptionHandler`): 500 cu detaliul fix, mesajul excepției nu ajunge la client, eroarea e logată la ERROR, 404 / 409 / 400 / 405 rămân cum erau, `AccessDeniedException` și `AuthenticationException` ies neatinse (`hasRootCauseInstanceOf`). Tipar: `online-shop-api/.../system/GlobalExceptionHandler.java` și `GlobalExceptionHandlerTest.java`.

Gata când (`C` cu `"capacity":1`, `TID` = fișa lui `prof@school.test`, `TID2` = a lui `prof2@school.test`, ambele din setup):

- `POST /api/enrollments {"courseId":<id>}` cu `student@school.test` → `201`, `location: /api/enrollments/<eid>`;
- aceeași cerere, a doua oară → `409`;
- aceeași cerere cu `student2@school.test` → `409`, `detail`: `Course '…' is full`;
- `PATCH /api/enrollments/<eid>/cancel` cu `student@school.test`, apoi înscrierea lui `student2@school.test` → `200`, apoi `201`; `GET /api/courses/<id> | jq .availableSeats` → `0`;
- `PUT /api/courses/<id>` cu prețul schimbat (`$ADMIN`), apoi `GET /api/enrollments/<eid2> | jq .pricePaid` cu `student2@school.test` → prețul vechi;
- `GET /api/enrollments/<eid2>` cu `student@school.test` → `404`;
- `GET /api/teaching/enrollments` cu `prof@school.test` → `200`; `jq '[.content[].courseId] | unique'` conține doar cursurile lui;
- `PATCH /api/teaching/enrollments/<eid2>/complete` cu `prof2@school.test` / cu `prof@school.test` → `404` / `200` (`status` = `COMPLETED`);
- același `complete` a doua oară → `409`;
- `DELETE /api/courses/<id>` cu `$ADMIN` (are înscrieri) → `409`;
- `GET /api/admin/enrollments?status=COMPLETED` cu `$ADMIN` / cu `$TEACHER` → `200` / `403`;
- `docker compose stop mysql; curl -s -w '\n%{http_code}' $API/api/courses; docker compose start mysql` → corpul cu `detail` `Unexpected server error` și, pe ultimul rând, `500`; în logul API apare eroarea reală (cererea durează ~1 min: timeout Hikari);
- API pornit pe baza de dezvoltare, cu profesorii și cursurile din F1–F3b în ea → pornește; `V5` și `V6` cu `success = 1`; `select count(*) from courses` ≥ 12;
- două cereri paralele pe ultimul loc (curs cu `capacity: 1`, `$STUDENT` și `$STUDENT2=$(token student2@school.test $PW)`): `(curl -s -o /dev/null -w '%{http_code}\n' -X POST $API/api/enrollments -H "$J" -H "$(H $STUDENT)" -d '{"courseId":<id>}' & curl -s -o /dev/null -w '%{http_code}\n' -X POST $API/api/enrollments -H "$J" -H "$(H $STUDENT2)" -d '{"courseId":<id>}' & wait)` → un `201` și un `409`;
- `mvn test` → verde (unit Mockito pe regulile de locuri și tranziții; `GlobalExceptionHandlerTest` cu MockMvc standalone).

## U-a — clientul: schelet, login, catalog

> Nu intră în cursul tău: fără interfață (client). `online-school-client/` rămâne doar cu `docker-compose.yaml` (MySQL + API în container), fără aplicație client; rutele pe care le-ar fi folosit ecranele se verifică cu `curl` în pașii de backend.

## U-b — clientul: formularul, „Cursurile mele”, înscrierile, „Cursanții mei”

> Nu intră în cursul tău: fără interfață (client). `online-school-client/` rămâne doar cu `docker-compose.yaml` (MySQL + API în container), fără aplicație client; rutele pe care le-ar fi folosit ecranele se verifică cu `curl` în pașii de backend.

## O — stiva în compose, nginx ca intrare unică

| | |
|---|---|
| Construiești | `online-school-ops/docker-compose.yaml`, compose-ul de server: toată stiva (`api` cu `build:`), nginx ca intrare unică pe 8190 |
| Tipar din model | „Ops” (compose, nginx cu șablon): `online-shop-ops/nginx/templates/` (inclusiv `security-headers.conf.template`) și serviciul `nginx` din `online-shop-ops/docker-compose.yaml`; rutele de autentificare ale modelului nu le urmezi |
| NEW | — |
| Migrări | — |
| Rute | — (aceleași, pe `http://localhost:8190`) |

- Local rămân compose-urile din `online-school-api` și `online-school-client` (scrise la pasul `compose-local`); nu se schimbă.
- `online-school-ops/docker-compose.yaml`: `mysql` (fără porturi publicate), `api` (`build: ../online-school-api`), `nginx` (`8190:80`, `API_UPSTREAM=http://api:8090`). `name: online-school`, volumul `mysql-data`.
- `api` primește din `.env` `DB_URL=jdbc:mysql://mysql:3306/online_school`, `DB_PASSWORD`, `JWT_SECRET`, `ADMIN_EMAIL`, `ADMIN_PASSWORD`, plus `server.forward-headers-strategy: framework`.
- Nginx (`default.conf.template` e serverul, `backend.conf.template` rutele): `/api/` → `API_UPSTREAM`; `/actuator/` nerutat (404); `/` listează căile; căile nu se taie. Swagger rămâne pe portul API-ului (8090), public.
- `resolver 127.0.0.11 valid=10s` și upstream-urile în variabile (`set $api_upstream …; proxy_pass $api_upstream;`), ca nginx să ia IP-ul nou după recrearea containerelor.
- `restart: unless-stopped` pe toate serviciile.
- Antetele `X-Frame-Options` (`SAMEORIGIN`) și `X-Content-Type-Options` (`nosniff`), puse de nginx (fără HSTS: local nu e HTTPS).
- `api` are healthcheck pe `/actuator/health` (imaginea are nevoie de `curl`); `nginx` pornește după `api` healthy.

Gata când:

- în `online-school-ops`: `docker compose config -q` → fără erori; `docker compose up -d --wait; echo $?` → `0`; `docker compose ps` arată `healthy` la `mysql` și `api`;
- `API=http://localhost:8190; code $API/api/courses` → `200`;
- `ADMIN=$(token $ADMIN_EMAIL $ADMIN_PASSWORD); curl -s $API/api/users/me -H "$(H $ADMIN)" | jq .roles` → `["ADMIN"]`;
- `code $API/actuator/health` → `404`; `code $API/o-cale-oarecare` → `404`;
- `curl -sI $API/api/courses | grep -iE '^(x-frame-options|x-content-type-options)'` → ambele antete;
- `docker compose ps --format '{{.Service}}: {{.Ports}}' | grep -E '^(api|mysql):'` → fără `->` (nepublicate);

## F5 — server MCP (`online-school-ai`)

> Nu intră în cursul tău: ține de partea de AI (`online-school-ai`), care nu se construiește aici.

| | |
|---|---|
| Construiești | serviciu Spring separat, server MCP cu permisiuni pe unealtă, rutat în nginx |

## F6 — asistent RAG (`online-school-ai`) + ecranul asistentului

> Nu intră în cursul tău: ține de partea de AI (`online-school-ai`), care nu se construiește aici.

| | |
|---|---|
| Construiești | indexare pe pgvector, căutare, răspuns prin Claude; ecranul asistentului în client |

