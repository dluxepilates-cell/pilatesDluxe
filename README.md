# PILATES D'LUXE — Full-Stack Booking Platform

A production-style booking website for **Pilates D'Luxe (Sec-14 Faridabad, India)**: members browse class
schedules, buy dynamic session plans in INR (e.g. "8 sessions in 30 days"), book weekly slots, and track
remaining credits + booking history. Studio admins manage plans and schedules via a CRUD console — every
value lives in PostgreSQL, nothing is hardcoded, and pricing edits go live instantly with no redeploy.

| Layer      | Stack |
|------------|-------|
| Frontend   | React 18 + TypeScript + Vite 6 + Tailwind CSS, React Query, React Hook Form + Zod, Axios (interceptors), react-router |
| Backend    | Java 21 + Spring Boot 3.3, Spring Security (JWT + BCrypt), Spring Data JPA, Flyway, springdoc-openapi (Swagger UI) |
| Database   | PostgreSQL 16 (Flyway migrations, 5 tables) |
| Deploy     | Frontend → Vercel • Backend + PostgreSQL → Render (free tier), Docker image included |

---

## 1. Repository layout

```
pilates-dluxe/
├── backend/                       # Spring Boot API (context path: /api)
│   └── src/main/
│       ├── java/com/pilatesdluxe/
│       │   ├── config/            # SecurityConfig, AppProperties, OpenApi, AdminInitializer
│       │   ├── common/            # ApiException hierarchy + GlobalExceptionHandler
│       │   ├── security/          # JwtService, JwtAuthFilter, refresh-cookie utils, OriginCheckFilter
│       │   ├── user/              # User entity, AuthService, AuthController, DTOs
│       │   ├── plan/              # Plan CRUD (public read / admin write)
│       │   ├── schedule/          # Weekly class slots CRUD
│       │   ├── credit/            # user_plan_credits: purchase, remaining sessions, expiry sweep
│       │   ├── booking/           # Booking engine (capacity, overlap, credit refund)
│       │   └── dashboard/         # Aggregated member dashboard endpoint
│       └── resources/
│           ├── application.yml    # All infra values from env vars
│           └── db/migration/      # V1__init.sql (5 tables), V2__seed_plans_schedules.sql
├── frontend/                      # React SPA (feature-based structure)
│   └── src/
│       ├── lib/                   # axios + interceptors, React Query client, toast, theme, formatters
│       ├── components/ui/         # Button/Input/Modal/etc. (forwardRef for RHF)
│       ├── components/layout/     # AppLayout navbar + route guards
│       ├── features/
│       │   ├── auth/              # AuthContext (refresh restore), login/register pages, Zod schemas
│       │   ├── plans/             # Public plan catalogue + purchase
│       │   ├── schedules/         # Booking grid with live seats-left
│       │   ├── dashboard/         # Credits, upcoming, history, stats
│       │   └── admin/             # Plans + Schedules CRUD consoles
│       └── types/api.ts           # TypeScript mirrors of backend DTOs
├── Dockerfile                     # Root-level multi-stage build (Render's default dockerfile path)
├── render.yaml                    # Render blueprint (API + free PostgreSQL)
└── README.md
```

## 2. Feature walkthrough

- **Auth**: email + password. Register → `USER` role. JWT **access token (15 min)** returned in the JSON body
  and kept **in memory only** on the SPA; the **refresh token (7 days)** is an opaque random string stored as a
  SHA-256 hash in `users` and delivered in an **HttpOnly, Secure, SameSite=None cookie** scoped to
  `path=/api/v1/auth`. Every refresh **rotates** the token; logout revokes the stored hash server-side.
  Bootstrap admin is created at startup from `ADMIN_EMAIL` / `ADMIN_PASSWORD`. BCrypt hashes are one-way, so a
  forgotten admin password is recovered by **rotation**: change `ADMIN_PASSWORD` and redeploy - the stored hash
  is updated on boot (members' passwords are never touched).
- **Plans (dynamic, INR)**: admins CRUD plans (`name`, `session count`, `validity days`, `price_inr`, `badge`,
  `active` toggle). Members see only active plans, sorted by price. Purchase snapshots the price into the
  credit bundle so later price edits never affect past buyers. *(Payment capture is mocked — see §7.)*
- **Schedules**: admins CRUD weekly slots (`class type`, `trainer`, ISO day 1–7, start time, duration,
  capacity, active toggle). The public grid shows any date within the 14-day booking window with **live
  seats-left** per slot.
- **Member roster (admin)**: staff console listing every member with contact info, active plan, remaining
  sessions, expiry alerts (bundles expiring within 7 days are flagged), upcoming booking counts and search
  by name/email/phone. Clicking a member opens their credit bundles + upcoming/history bookings.
  *(Trainers are currently names on schedules, not login accounts — a `TRAINER` role with per-trainer views
  would be the natural next increment.)*
- **Booking engine**: consumes the **earliest-expiring usable credit** (row-locked `SELECT … FOR UPDATE`), a
  **pessimistic lock on the schedule row** serialises concurrent bookings (no overbooking), a partial unique
  index blocks double-booking the same slot, and an overlap check prevents two classes in the same time window.
  Cancelling refunds the session credit while the bundle is still valid.
- **Dashboard**: one call (`/v1/dashboard/me`) returns credits with progress, upcoming bookings, history and
  stats (sessions left / used / upcoming). An hourly scheduled sweep marks expired bundles `EXPIRED`.

### API surface (base URL `{host}/api/v1`)

| Method & path | Access | Purpose |
|---|---|---|
| `POST /auth/register` · `POST /auth/login` · `POST /auth/refresh` · `POST /auth/logout` | public | account + session lifecycle |
| `GET /auth/me` | authenticated | current profile |
| `GET /plans`, `GET /plans/{id}` | public | active plan catalogue |
| `GET /schedules?date=YYYY-MM-DD` | public | weekly grid + seats left |
| `POST /credits/purchase`, `GET /credits/me` | USER | buy plans, list credit bundles |
| `POST /bookings`, `GET /bookings/me`, `GET /bookings/me/history`, `POST /bookings/{id}/cancel` | USER | booking engine |
| `GET /dashboard/me` | USER | aggregated dashboard |
| `GET/POST/PUT/DELETE /admin/plans…` | **ADMIN** | plan CRUD |
| `GET/POST/PUT/DELETE /admin/schedules…` | **ADMIN** | schedule CRUD |
| `GET /admin/members?q=`, `GET /admin/members/{id}` | **ADMIN** | member roster (plan status, sessions left, expiry alerts) + per-member credit/bookings drill-down |
| `GET /actuator/health` | public | Render health check |
| Swagger UI | public | `{host}/api/swagger-ui.html` (+ `/api/v3/api-docs`) |

Errors are a consistent JSON envelope: `{timestamp, status, error, message, path, fieldErrors?}` produced by a
single `GlobalExceptionHandler` (validation → 400 with per-field messages, duplicates/conflicts → 409,
RBAC → 403, unauthenticated → 401, unexpected → 500 with no stack-trace leak).

## 3. Local development

### Fastest way — the `dev.sh` launcher

```bash
cd pilates-dluxe
./dev.sh all        # starts PostgreSQL + backend + frontend and waits for health checks
./dev.sh status     # shows what is running on :5432 / :8080 / :5173
./dev.sh stop       # stops backend + frontend   (./dev.sh stop all also stops PostgreSQL)
./dev.sh backend    # start just the API          (./dev.sh frontend for just the SPA)
```

The script auto-finds Java 21 / Maven / Node (PATH → `JAVA_HOME` → `/Library/Java/JavaVirtualMachines` →
`~/.nvm/*` → the local `tools/` dir), validates macOS's `/usr/bin/java` stub, builds the backend jar on first
run, runs `npm install` when `node_modules` is missing, and initialises the local Postgres cluster on first
run. Logs land in `.dev-logs/`. Override paths with `PILATES_TOOLS_DIR`, `PILATES_PG_BIN`, `PILATES_PGDATA`.

### Manual step-by-step

Prerequisites: **Java 21**, **Maven 3.9+**, **Node 20+**, and a PostgreSQL 16 instance
(Docker example below; any Postgres works — adjust `DB_URL`).

```bash
# 1) Database (Docker) — skip if you already run PostgreSQL
docker run --name pilates-pg -e POSTGRES_USER=pilates -e POSTGRES_PASSWORD=pilates \
  -e POSTGRES_DB=pilates_dluxe -p 5432:5432 -d postgres:16

# 2) Backend — Flyway creates all tables and seeds plans/schedules on first boot
cd backend
cp .env.example .env.local          # optional; or export the vars below
DB_URL=jdbc:postgresql://localhost:5432/pilates_dluxe \
DB_USERNAME=pilates DB_PASSWORD=pilates \
JWT_SECRET=local-dev-secret-that-is-at-least-32-chars! \
CORS_ORIGIN=http://localhost:5173 \
mvn spring-boot:run
# → API on http://localhost:8080/api  (Swagger UI: http://localhost:8080/api/swagger-ui.html)

# 3) Frontend
cd ../frontend
cp .env.example .env.local          # sets VITE_API_BASE_URL=http://localhost:8080/api/v1
npm install
npm run dev                         # → http://localhost:5173
```

**Default logins** (change via env in production):

| Role | Email | Password |
|---|---|---|
| ADMIN | `admin@pilatesdluxe.in` | `Admin@12345` (from `ADMIN_PASSWORD`) |
| USER  | register any member from the UI | — |

**Quality gates**

```bash
cd backend  && mvn test        # 23 unit tests (JWT, auth service, booking engine rules, admin roster)
cd frontend && npm run build   # tsc --noEmit + Vite production build
```

An end-to-end smoke suite (register → login → refresh-rotation → purchase → book → double-book → cancel →
refund → RBAC → admin CRUD → swagger) was executed against a live API + PostgreSQL; all 29 checks pass.

## 4. Environment variables

### Backend (`backend/.env.example`)

| Variable | Example | Notes |
|---|---|---|
| `DB_URL` | `jdbc:postgresql://localhost:5432/pilates_dluxe` | full JDBC URL (local dev). On Render, `DB_HOST`/`DB_PORT`/`DB_NAME` are injected instead and composed into the JDBC URL |
| `DB_USERNAME` / `DB_PASSWORD` | `pilates` / `pilates` | DB credentials |
| `JWT_SECRET` | 32+ random chars | **must** be ≥32 chars; app refuses to boot otherwise |
| `CORS_ORIGIN` | `https://your-app.vercel.app` | comma-separated allowed origins; never `*` |
| `ADMIN_EMAIL` / `ADMIN_PASSWORD` | `admin@pilatesdluxe.in` / strong password | bootstrap admin; created if missing, password **rotated on boot** when the env value changes |
| `PORT` | `8080` | Render injects this automatically |

### Frontend (`frontend/.env.example`)

| Variable | Example | Notes |
|---|---|---|
| `VITE_API_BASE_URL` | `https://your-api.onrender.com/api/v1` | context path `/api` + version `/v1` |

## 5. Deploying free (Render + Vercel)

### Backend + PostgreSQL on Render

1. Push this repo to GitHub.
2. In Render: **New → Blueprint**, select the repo — `render.yaml` provisions:
   - `pilates-dluxe-api` (Docker, free plan, health check `/api/actuator/health`)
   - `pilates-dluxe-db` (free PostgreSQL).
   - The blueprint injects `DB_HOST` / `DB_PORT` / `DB_NAME` / `DB_USERNAME` / `DB_PASSWORD` from the database
     service; `application.yml` composes the JDBC URL from them. (Render's raw `connectionString` is a
     `postgres://` URL, which Spring's datasource cannot use directly — that's why the parts are wired instead.)
3. Set the two manual env vars on the API service:
   - `JWT_SECRET` (or let the blueprint `generateValue` handle it) —
   - `CORS_ORIGIN` → your Vercel URL(s), e.g. `https://pilates-dluxe.vercel.app` (comma-separate extra domains)
   - `ADMIN_PASSWORD` → a strong production password.
4. Deploy. Flyway runs `V1`/`V2` migrations on boot; the bootstrap admin is created automatically.
5. API base URL: `https://pilates-dluxe-api.onrender.com/api/v1`.

> **Free-tier realities**: Render free web services sleep after ~15 min idle (first request can take ~50 s to
> warm up), and Render's free PostgreSQL expires after **30 days** — upgrade or re-create the database then.

### Frontend on Vercel

1. **New Project → Import** the same GitHub repo.
2. **Root Directory**: `frontend` (Vercel auto-detects Vite via `frontend/vercel.json`).
3. Env var: `VITE_API_BASE_URL=https://pilates-dluxe-api.onrender.com/api/v1`.
4. Deploy → set the produced URL as `CORS_ORIGIN` on the Render API (step 3 above) and redeploy the API.
   SPA routing works via the `vercel.json` rewrite.

**Cookie note for the deployed pair**: the refresh cookie uses `SameSite=None; Secure` because the Vercel and
Render domains are cross-site; that is also why `CORS_ORIGIN` must list the exact frontend origin with
`allow-credentials=true`, and why cookie-authenticated endpoints additionally validate the `Origin` header.

## 6. Security notes (audit summary)

- Passwords: **BCrypt** hashes only; identical error message for unknown-email vs wrong-password (no user enumeration).
- Access token: short-lived (15 min), HMAC-SHA256 signed, `role` claim; **never stored in localStorage** — memory-only on the SPA.
- Refresh token: 384-bit random, SHA-256-hashed at rest, rotated on every use, revoked on logout, scoped cookie path, single active session per user.
- RBAC enforced **server-side** (`/v1/admin/**` → `hasRole(ADMIN)`); frontend guards are UX only.
- Validation both ends: Bean Validation on every request record + Zod schemas mirroring them in the SPA.
- `ddl-auto: validate` — Hibernate never mutates the schema; Flyway owns it.
- Global exception handler: no stack traces or SQL details in responses; DB constraint races surface as 409.
- Concurrency: pessimistic row locks on the schedule + credit rows make booking overbooking-proof.
- Timezone: JVM pinned to `Asia/Kolkata` so booking dates/expiry behave correctly on UTC cloud hosts.

## 7. Known limitations / next steps

- **Payments are mocked**: `POST /credits/purchase` grants credits immediately. For production, integrate
  Razorpay/PayU: create an order server-side, capture the webhook, and only then insert the credit bundle.
- Single active refresh token per user (one device session) — a `refresh_tokens` table would allow multiple devices.
- Trainers are names on schedules, not login accounts — a `TRAINER` role with per-trainer class views is the
  natural next increment.
- Emails/SMS (booking confirmations, expiry reminders) are out of scope; `user_plan_credits.expires_at`
  already drives the hourly expiry sweep.

## 8. Changes vs. the initial attached code

The starting point was a single-file React demo (`src/App.jsx`) with mock data, a fake OTP login and client-side
state. Key changes (all marked inline with `// CHANGE:` comments):

| Area | Before (attached demo) | Now |
|---|---|---|
| Auth | Demo OTP flow, client-only session | JWT + BCrypt + HttpOnly rotating refresh cookie, DB-backed users |
| Plans/pricing | Hardcoded `INITIAL_PLANS` array | PostgreSQL `plans` table, admin CRUD, instant live updates |
| Schedule/booking | Mock 5 "reformer beds", local state | `schedules` + `bookings` tables, capacity + overlap + credit logic server-side |
| Credits | `userMembership` state object | `user_plan_credits` table, purchase snapshot, expiry sweep, refunds |
| Dashboard | None | `/dashboard/me` aggregation + UI (credits, history, stats) |
| Frontend | One 750-line `.jsx` file | TypeScript + Vite + Tailwind, feature-based modules, React Query, RHF + Zod, axios interceptors |
| Backend | None | Spring Boot 3 API with layered services, DTOs, Flyway, Swagger, global error handling |
| Tests | None | 23 backend unit tests + 29-check API smoke suite, both green |

## 9. Useful commands

```bash
# Backend
mvn spring-boot:run                          # dev server (with env vars)
mvn test                                     # unit tests
mvn -DskipTests package && java -jar target/pilates-dluxe-backend-1.0.0.jar

# Frontend
npm run dev                                  # Vite dev server
npm run build                                # type-check + production bundle
npm run preview                              # serve the production build

# Database
psql $DB_URL -U pilates                      # Flyway history: SELECT * FROM flyway_schema_history;
```
