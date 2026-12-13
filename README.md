# Forex Academy

Forex Academy is a prototype Forex education platform with:

- **Android app** (`app/`): Jetpack Compose learner experience (courses, lessons, quizzes, AI tutor, virtual trading terminal) plus an admin CMS screen.
- **Web admin CMS** (`web/`): Next.js dashboard for media/AI-content workflows (currently prototype UI, server-verified admin password gate).
- **Supabase schema** (`supabase/migrations/`): PostgreSQL schema/RLS migrations for profiles, courses/modules/lessons, quizzes, media assets, AI jobs, and subscriptions.

> Status: **prototype / in active hardening**. Several flows are demo-only (in-memory state, simulated uploads, no real storage/AI backend wiring). See [Known limitations](#known-limitations).

## Repository layout

```text
app/                    Android app (Kotlin + Jetpack Compose)
web/                    Next.js admin CMS (TypeScript + Tailwind)
supabase/migrations/    SQL migrations (schema + RLS hardening)
docs/                   Architecture / phase-1 requirements notes
.env.example            Android/AI Studio build-time env defaults (secrets plugin)
web/.env.example        Web admin runtime env vars
```

## Web admin CMS (`web/`)

### Requirements

- Node.js 22+ (CI uses Node 22)
- npm

### Setup

```bash
cd web
npm ci
cp .env.example .env.local
```

Set at least:

```bash
ADMIN_DASHBOARD_PASSWORD=change-me-to-a-strong-password
ADMIN_SESSION_SECRET=change-me-to-a-long-random-secret
```

The admin dashboard is **default-deny**. If `ADMIN_DASHBOARD_PASSWORD` is not configured, sign-in is unavailable and admin routes remain locked.

### Run / checks

```bash
npm run dev        # http://localhost:3000
npm run lint
npm run typecheck
npm run test
npm run build
```

### Web auth notes

- `/`, `/media`, `/ai-studio` are protected by `web/middleware.ts`.
- `/api/auth/login` verifies the configured password server-side and sets an `httpOnly` signed session cookie.
- This is a minimal server-verified gate for the prototype; wire Supabase Auth/role claims for production.

## Android app (`app/`)

### Requirements

- Android Studio / Android SDK (project targets `compileSdk 36`, `minSdk 24`)
- JDK compatible with the configured AGP/Kotlin toolchain
- Firebase project config if you want Firebase-backed features (`google-services.json`) — not committed

### Environment / secrets

The Android build uses the Secrets Gradle Plugin (`.env` / `.env.example`):

```bash
# .env.example (defaults)
GEMINI_API_KEY=...
RECAPTCHA_SITE_KEY=
```

- `RECAPTCHA_SITE_KEY` is required for Firebase App Check in **release** builds. If missing, App Check is not installed and the app logs an explicit error (it does not silently pretend to be protected).
- Do not commit real secrets. `.env`, keystores, and `google-services.json` are gitignored.

### Debug keystore (local)

`app/build.gradle.kts` references `${rootDir}/debug.keystore` for the debug signing config. The keystore is **not committed**. Generate one locally:

```bash
keytool -genkeypair -v \
  -keystore debug.keystore \
  -storepass android \
  -alias androiddebugkey \
  -keypass android \
  -keyalg RSA -keysize 2048 -validity 10000 \
  -dname "CN=Android Debug,O=Android,C=US"
```

Release signing expects `KEYSTORE_PATH` / `STORE_PASSWORD` / `KEY_PASSWORD` (or the configured keystore path).

### Build / test

```bash
./gradlew :app:testDebugUnitTest
./gradlew :app:assembleDebug
```

(Use a local Android SDK + JDK; CI currently validates the web app.)

### Native app notes (current implementation)

- **Local-first persistence (Room):** courses/modules/lessons/quiz/media/chat/session and virtual-trading state (account, positions, pending orders, closed trades, settings) are persisted locally in `forex_academy.db`.
- **Auth:** Firebase Auth email/password sign-in/sign-up/sign-out is wired in code. When Firebase is not configured, sign-in fails with a clear message (no fake auth). Signed-in users default to `STUDENT`; admin role requires a verified server-side role source (not self-assigned on client).
- **Admin CMS:** real device file picker (SAF) captures file name/size/URI metadata; assets are stored locally and AI analysis runs through the configured Firebase AI model when available.
- **Trading:** virtual trading state is persisted across restarts; live FX spot rates are anchored from the public Frankfurter API when available (graceful offline fallback to baseline simulation).
- **Supabase backend:** when `SUPABASE_URL` / `SUPABASE_ANON_KEY` are configured (see `.env`), auth runs through Supabase GoTrue (profile role fetched from `profiles`), published courses sync into Room preserving local progress/enrollment, and admin media uploads go to the `course-media` bucket and are registered in `media_assets`. Without config the app runs local-first and says so in the UI.

## Supabase (live)

Project: **Forex-Academy** — ref `mcgrjuwkwzyymqkeoiky`, org `qqiokjavfasoipklhlyt`,
region `eu-west-1`, Postgres 17.12, status `ACTIVE_HEALTHY`.

Applied migrations (all verified as applied on the live project):

| Migration | Purpose |
| --- | --- |
| `20261211000000_initial_schema.sql` | Base schema: profiles, courses/modules/lessons, media assets, AI jobs, quizzes, progress, subscriptions + initial RLS |
| `20261212000000_security_hardening.sql` | `is_admin()`/`has_active_subscription()`, profile bootstrap trigger, constrained statuses, unique ordering indexes, tightened RLS, `lesson_previews` / `quiz_questions_public` safe views |
| `20261213000000_app_wiring.sql` | `ai_studio_configs` table + admin policy, `course-media` bucket (private, 250 MB, MIME allow-list) + storage policies |
| `20261213000001_admin_bootstrap.sql` | First-ever signup becomes `super_admin` (then students); trusted server roles may assign roles; `role_change_audit` |
| `20261213000002_seed_courses_modules.sql` | Authored course catalogue + module structure |
| `20261213000003_seed_lessons.sql` | 11 authored lessons with objectives and terminology |
| `20261213000004_policy_function_grants.sql` | Fixes `permission denied for function is_admin` on public reads; adds argument-free `is_subscriber()` |
| `20261213000005_seed_quizzes_plans.sql` | 8 quiz questions + subscription plan catalogue |
| `20261213000006_fix_role_escalation.sql` | **Security fix** — closes self-promotion to `super_admin` |
| `20261213000007_admin_profile_management.sql` | Admins can promote/provision other users |

Apply in filename order with the Supabase CLI (`supabase db push`) or the dashboard
SQL editor.

### How authorisation actually behaves (verified against the live database)

Verified by executing statements as `anon`, as a student JWT, and as an admin JWT:

| Check | Result |
| --- | --- |
| `anon` reads published courses | 3 rows |
| `anon` reads `lesson_previews` | 11 rows |
| `anon` reads raw `lessons` / `quizzes` / `profiles` / `media_assets` / `ai_studio_configs` | 0 rows |
| `anon` inserts a course | denied (RLS) |
| Student reads full lesson rows (no subscription) | 0 rows |
| Student reads `quiz_questions_public` | 8 rows (no answer key exposed) |
| Student reads another user's profile | 0 rows |
| Student promotes self to `super_admin` | **denied** (`42501`) |
| Student inserts a profile row with a privileged role | denied (RLS) |
| Student self-grants an active subscription | denied (RLS) |
| Student updates course content | 0 rows affected |
| Student writes another user's lesson progress | denied (RLS) |
| Student writes a `course-media` storage object | denied (RLS) |
| Student edits own name | allowed (role pinned) |
| Admin reads all lessons/drafts/profile/plans | allowed |
| Admin promotes a student | allowed **and** written to `role_change_audit` |
| Admin registers a media asset + storage object | allowed |

Two real defects were found by this testing and fixed in migrations 06/07:

1. **Privilege escalation.** `protect_profile_role()` trusted `session_user`, which is the
   *login* role and does not change under `set role`. Any `postgres` connection that switched
   to `authenticated` bypassed the guard, so a student could set their own role to
   `super_admin`. The function now trusts only the effective role, and the self-service
   update policy additionally pins the `role` column through `role_is_unchanged()`.
2. **Promotion was impossible.** The only `profiles` UPDATE policy was own-row, so an admin
   promoting another user matched zero rows and failed silently. Fixed with an explicit
   admin policy.

### Provisioning the first administrator

The first account that completes signup on an empty database is assigned `super_admin`
by the `on_auth_user_created` trigger. Every later signup is a `student`. Role changes are
recorded in `public.role_change_audit` (admin-readable) and can be performed only by a
`super_admin` or a trusted server context.

## Live deployment (Vercel)

Project: **forex-academy** — `prj_7yUFyhQWNUqHEdv0qsD8CLd9bKJo`, team `dev940's projects`
(`team_VIf8LhmnRfPgxe9TZW7oSork`), root directory `web/`, framework `nextjs`, region `iad1`.

| URL | Purpose |
| --- | --- |
| https://forex-academy-dev940s-projects.vercel.app | Production alias (current: `730ba0c`) |
| https://forex-academy-git-arena-90af105c-forex-academy-dev940s-projects.vercel.app | Branch alias |

Environment variables set on the project (Production, Preview, Development):

- `NEXT_PUBLIC_SUPABASE_URL`
- `NEXT_PUBLIC_SUPABASE_ANON_KEY`
- `SUPABASE_SERVICE_ROLE_KEY` — stored as a **sensitive** Vercel var (write-only in the
  dashboard, never in the repo, never exposed to the browser bundle). Used only by
  `POST /api/admin/users` to send Supabase Auth invites, after the caller is re-checked as
  `super_admin` server-side.

**Not set (deliberately reported, not faked):**

- `GEMINI_API_KEY` / `OPENAI_API_KEY` — `/api/ai/generate` returns `503` without one.

Supabase Auth is configured for this deployment: `site_url` is the production alias and the
redirect allow-list covers both aliases plus `localhost:3000`. Email auto-confirm is enabled
because no SMTP provider is connected, so confirmation emails cannot be delivered.

Vercel refused the first build with `VULNERABLE_NEXTJS_VERSION` (Next 15.1.0 is on its
blocklist). The app now runs Next **15.5.29**.

### Hiding the sign-in page

Set `CMS_LOGIN_KEY` (on Vercel and in `web/.env.local`) to make `/login` answer a plain
`404` to everyone. The owner reaches the form at:

```
https://forex-academy-dev940s-projects.vercel.app/login?key=<CMS_LOGIN_KEY>
```

The key is exchanged for a 12-hour `httpOnly` cookie (`fa_login_gate`) and stripped from the
address bar on the first request, so it does not linger in browser history. `/auth/callback`,
`/auth/signout` and `/auth/unreachable` stay reachable because they are what a valid session
depends on; none of them exposes a sign-in form.

The gate is **fail-safe**: with `CMS_LOGIN_KEY` unset the check is disabled entirely, so a
missing variable can never lock you out of the CMS.

### Signing out

`POST /auth/signout` clears the session through the server-side Supabase client (the same
cookie adapter that wrote the cookies) and returns a `303` to `/login`. It is `POST`-only so a
third-party page cannot log an admin out with `<img src="/auth/signout">`. Both the CMS sidebar
and the "Administrator access required" screen use a real form submit, so sign-out works with
JavaScript disabled.

### First sign-in

The database is empty of users, so the **first account to sign up becomes `super_admin`**.
Sign up at `/login`, then the admin CMS is reachable at `/`. Subsequent signups are students
and can be promoted on `/users`.

## Security / hardening notes

- Admin surfaces are default-deny on both web and Android. The web CMS checks the role
  server-side on every request (`requireAdminApi`), not just in the UI.
- All write endpoints validate input server-side and whitelist columns; unknown fields are
  rejected rather than ignored.
- Content with learner progress cannot be deleted (courses or lessons): the API returns
  `409` and suggests unpublishing, so learner history is never silently destroyed.
- Quiz answer keys never leave the database: students read `quiz_questions_public`, which
  omits `correct_answer_index`.
- The `course-media` bucket is private; reads are admin-only or via short-lived signed URLs.
  Failed catalogue inserts roll back the uploaded object to avoid orphans.
- Android backup is disabled (`android:allowBackup="false"`) with restrictive extraction
  rules; secrets live in gitignored `.env` files.
- Firebase App Check release misconfiguration is surfaced loudly (no silent skip).

## Known limitations

- **The deployed site was not HTTP-tested from the build sandbox**: it can reach only
  GitHub/npm/PyPI, so neither `*.supabase.co` nor `*.vercel.app` resolves from here. The Vercel
  build itself completed and was promoted to production (`READY`), and auth/DB behaviour was
  verified inside Postgres by switching roles. The browser flow needs one confirmation run.
- Android was not compiled: no JDK/Android SDK in this environment. The native upload path
  (Storage upload → `media_assets` insert → AI analysis → status update) is implemented but
  unbuilt.
- No payment provider is integrated: subscription plans are real catalogue rows, but
  subscribing does not create a `subscriptions` row or charge anyone.
- Media assets uploaded from Android are registered and analysed, but the AI summary is
  produced by the device model, not a server worker re-validating content.
- `/api/ai/generate` requires `GEMINI_API_KEY` or `OPENAI_API_KEY`; without one it returns
  `503` rather than fabricating an answer.
- No SMTP provider is connected, so Supabase Auth cannot deliver confirmation or invite
  emails. Email auto-confirm is enabled to keep signup usable; invites created through
  `/users` exist in `auth.users` and the invitee must be told out-of-band to sign up with
  that address and the password reset flow.

## CI

GitHub Actions workflow: `.github/workflows/ci.yml` (web lint, typecheck, test, build).
