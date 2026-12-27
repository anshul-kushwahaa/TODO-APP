<div align="center">

# ✔ TaskFlow

**A full-stack, multi-user task manager built with Java 25 and Spring Boot.**

JWT authentication · smart views · live dashboard · light/dark theme

![Java](https://img.shields.io/badge/Java-25-orange) ![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4-6DB33F) ![Tests](https://img.shields.io/badge/tests-12%20passing-brightgreen) ![Frontend](https://img.shields.io/badge/frontend-vanilla%20JS-F7DF1E)

</div>

![Dashboard](docs/screenshots/dashboard.png)

<table>
  <tr>
    <td width="50%"><img src="docs/screenshots/tasks-dark.png" alt="Task list in dark mode"></td>
    <td width="50%"><img src="docs/screenshots/login.png" alt="Login screen"></td>
  </tr>
</table>

## Features

**Product**
- Register / log in with stateless JWT auth and BCrypt-hashed passwords; per-user data isolation
- Dashboard: stat cards, completion donut, 7-day created-vs-completed chart, priority breakdown, "Up next"
- Smart views: All, Today, Upcoming (next 7 days), Overdue, Completed, plus one view per category
- Tasks with priority, due date, category and description; quick-add bar and full edit dialog
- Search, priority filter, sorting and server-side pagination
- Toasts with **Undo** after delete, "Clear completed", keyboard shortcuts (`N` new, `/` search, `T` theme, `Esc`)
- Responsive layout (collapsible sidebar on mobile), light/dark theme, accessible markup, skeleton loading

**Engineering**
- Layered Spring Boot architecture (controller → service → repository) with DTO records
- Dynamic filtering through composable JPA `Specification`s
- RFC 7807 `ProblemDetail` errors with per-field validation messages
- 12 MockMvc integration tests (auth, CRUD, ownership isolation, filters, stats, activity, bulk delete)
- Dockerfile + docker-compose (MySQL, API, nginx frontend)

## Tech stack
Java 25 · Spring Boot 4 · Spring Security (OAuth2 resource server, HS256 JWT) · Spring Data JPA ·
H2 / MySQL · Bean Validation · JUnit 5 + MockMvc · Vanilla JavaScript (no build step) · Docker

## Architecture
```
todoapp/
├── frontend/      static SPA (index.html, app.js, style.css)
└── backend/src/main/java/com/todoapp
    ├── controller/   REST endpoints (Auth, Todo)
    ├── service/      business logic, transactions, ownership checks
    ├── repository/   Spring Data JPA + composable Specifications
    ├── security/     SecurityConfig (filter chain, CORS, JWT encoder/decoder), JwtService
    ├── model/ dto/   JPA entities; request/response records (entities never leak to the API)
    └── exception/    GlobalExceptionHandler (@RestControllerAdvice)
```

## Run locally
Requires **JDK 25** and any static file server.

```bash
# 1) backend  ->  http://localhost:8080   (H2 file database in backend/data/)
cd todoapp/backend
./mvnw spring-boot:run          # Windows: mvnw.cmd spring-boot:run

# 2) frontend ->  http://localhost:5500   (this is the origin allowed by CORS)
cd todoapp/frontend
python -m http.server 5500      # or: npx serve -l 5500 .
```
Open http://localhost:5500, create an account and start adding tasks.

Run the tests: `cd todoapp/backend && ./mvnw test`

### Configuration (environment variables)
| Variable | Default | Purpose |
|---|---|---|
| `JWT_SECRET` | dev value | HS256 signing key, **min 32 chars. Set your own for any deployment** |
| `JWT_EXPIRATION_MINUTES` | `1440` | token lifetime |
| `DB_URL` / `DB_USER` / `DB_PASSWORD` | H2 file DB | e.g. `jdbc:mysql://localhost:3306/todoapp?createDatabaseIfNotExist=true` |
| `CORS_ORIGINS` | `http://localhost:5500,http://127.0.0.1:5500` | comma-separated allowed origins |

### Docker
```bash
cd todoapp
docker compose up --build       # MySQL + API + frontend  ->  http://localhost:5500
```
Put `JWT_SECRET` and `DB_PASSWORD` in a `.env` file next to `docker-compose.yml` (it is git-ignored).

## API
All `/api/todos/**` routes need `Authorization: Bearer <token>`.

| Method | Path | Description |
|---|---|---|
| POST | `/api/auth/register` | create account, returns token |
| POST | `/api/auth/login` | returns token |
| GET | `/api/auth/me` | current user |
| GET | `/api/todos` | list. Params: `completed`, `priority`, `category`, `q`, `overdue`, `dueFrom`, `dueTo` (ISO dates), `page`, `size` (max 100), `sortBy` (`createdAt`, `dueDate`, `title`, `updatedAt`), `dir` |
| GET | `/api/todos/stats` | dashboard counters |
| GET | `/api/todos/activity?days=7` | created/completed per day (zero-filled) |
| GET | `/api/todos/categories` | the user's distinct categories |
| DELETE | `/api/todos/completed` | delete all completed todos, returns `{deleted: n}` |
| GET | `/api/todos/{id}` | single todo |
| POST | `/api/todos` | create |
| PUT | `/api/todos/{id}` | replace |
| PATCH | `/api/todos/{id}` | partial update (non-null fields only) |
| DELETE | `/api/todos/{id}` | delete |

Example:
```bash
TOKEN=$(curl -s -X POST localhost:8080/api/auth/register -H 'Content-Type: application/json' \
  -d '{"username":"demo","password":"password123"}' | jq -r .token)

curl -s -X POST localhost:8080/api/todos -H "Authorization: Bearer $TOKEN" -H 'Content-Type: application/json' \
  -d '{"title":"Ship it","priority":"HIGH","dueDate":"2026-12-31","category":"Work"}'
```

## Design decisions
- **Stateless auth:** JWTs signed with HS256; the server keeps no sessions, so it scales horizontally.
- **Ownership checks in the query:** todos are looked up by `id AND owner`, so other users' data looks like it doesn't exist (404, not 403), which avoids leaking that an id exists.
- **Specifications over query methods:** filters combine freely without a method per combination.
- **DTOs everywhere:** entities are never serialized directly, so the API can evolve independently of the schema.

## Roadmap
Refresh tokens · rate limiting on `/api/auth/*` · Flyway migrations instead of `ddl-auto=update` ·
subtasks and tags · OpenAPI docs · CI pipeline
