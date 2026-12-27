# TaskFlow – Full-Stack Todo Manager

A multi-user task manager with JWT authentication, a REST API and a dependency-free
single-page frontend.

**Stack:** Java 25 · Spring Boot 4 · Spring Security (OAuth2 resource server, HS256 JWT) ·
Spring Data JPA (Specifications) · H2 / MySQL · Bean Validation · JUnit 5 + MockMvc ·
Vanilla JS (ES2020) · Docker

## Features
**Product**
- Register / log in with stateless JWT auth and BCrypt-hashed passwords; per-user data isolation
- Dashboard: stat cards, completion donut, 7-day created-vs-completed chart, priority breakdown, "Up next"
- Smart views: All, Today, Upcoming (next 7 days), Overdue, Completed, plus one view per category
- Tasks with priority, due date, category and description; quick-add bar and full edit dialog
- Search, priority filter, sorting and server-side pagination
- Toasts with **Undo** after delete, "Clear completed", keyboard shortcuts (`N` new, `/` search, `Esc`)
- Responsive layout (collapsible sidebar on mobile), light/dark theme, accessible markup, skeleton loading

**Engineering**
- Layered Spring Boot architecture (controller → service → repository) with DTO records
- Dynamic filtering through composable JPA `Specification`s
- RFC 7807 `ProblemDetail` errors with per-field validation messages
- 12 MockMvc integration tests (auth, CRUD, ownership isolation, filters, stats, activity, bulk delete)
- Dockerfile + docker-compose (MySQL, API, nginx frontend)

## Architecture
```
frontend/   static SPA (index.html, app.js, style.css)
backend/src/main/java/com/todoapp
  controller/   REST endpoints (Auth, Todo)
  service/      business logic, transactions, ownership checks
  repository/   Spring Data JPA + composable Specifications for dynamic filtering
  security/     SecurityConfig (filter chain, CORS, JWT encoder/decoder), JwtService
  model/ dto/   JPA entities; request/response records (entities never leak to the API)
  exception/    GlobalExceptionHandler (@RestControllerAdvice)
```

## Run locally
Requires JDK 25 and any static file server.
```bash
# backend  (http://localhost:8080, H2 file DB in backend/data/)
cd backend && ./mvnw spring-boot:run

# frontend (http://localhost:5500 – the origin allowed by CORS)
npx serve -l 5500 frontend        # or: python -m http.server 5500 --directory frontend
```
Run the tests: `cd backend && ./mvnw test`

### Configuration (environment variables)
| Variable | Default | Purpose |
|---|---|---|
| `JWT_SECRET` | dev value | HS256 signing key, **min 32 chars – set it in production** |
| `JWT_EXPIRATION_MINUTES` | `1440` | token lifetime |
| `DB_URL` / `DB_USER` / `DB_PASSWORD` | H2 file DB | e.g. `jdbc:mysql://localhost:3306/todoapp?createDatabaseIfNotExist=true` |
| `CORS_ORIGINS` | `http://localhost:5500,http://127.0.0.1:5500` | comma-separated allowed origins |

### Docker
`docker compose up --build` starts MySQL, the API and the frontend (http://localhost:5500).

## API
All `/api/todos/**` routes need `Authorization: Bearer <token>`.

| Method | Path | Description |
|---|---|---|
| POST | `/api/auth/register` | create account, returns token |
| POST | `/api/auth/login` | returns token |
| GET | `/api/auth/me` | current user |
| GET | `/api/todos` | list. Params: `completed`, `priority`, `category`, `q`, `overdue`, `dueFrom`, `dueTo` (ISO dates), `page`, `size` (≤100), `sortBy` (`createdAt`,`dueDate`,`title`,`updatedAt`), `dir` |
| GET | `/api/todos/stats` | dashboard counters |
| GET | `/api/todos/activity?days=7` | created/completed per day (zero-filled) |
| DELETE | `/api/todos/completed` | delete all completed todos, returns `{deleted: n}` |
| GET | `/api/todos/categories` | the user's distinct categories |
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

## Possible next steps
Refresh tokens, rate limiting on `/api/auth/*`, Flyway migrations instead of `ddl-auto=update`,
tags/subtasks, OpenAPI docs, CI pipeline.
