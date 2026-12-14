# LeadOra

Lead generation and management SaaS. Modular Spring Boot monolith + React app + PostgreSQL.

```
leadora/
├── frontend/     React 18 + TypeScript + Vite + MUI (UI)
├── backend/      Java 21 + Spring Boot 3.3 (REST API, JWT auth)
├── database/     Flyway migrations (PostgreSQL)
└── deployment/   Dockerfiles, Nginx, Docker Compose for OCI
```

## Roadmap status

| Phase | Feature | Status |
|---|---|---|
| 1 | Lead capture and manual import (form + CSV) | Built |
| 1 | Lead management dashboard | Built |
| 1 | Follow-up reminders (tasks, due dates, overdue) | Built (in-app reminders) |
| 1 | Sales pipeline (drag-and-drop board) | Built |
| Foundation | Auth, organizations, roles (Admin/Member), password reset | Built (password reset requires SMTP) |
| 2 | WhatsApp and email integration | Built (manual sends) |
| 2 | AI lead scoring | Built (explainable local scoring rules) |
| 2 | Automated follow-ups | Built (in-app reminders; no automatic external sends) |
| 3 | Lead discovery, verified business database | Built (authorized CSV/manual sources and verification workflow) |

## Run locally

Requires Java 21, Maven, Node 20+, Docker.

```bash
# 1. Database
docker compose -f docker-compose.dev.yml up -d

# 2. Backend (http://localhost:8080, Swagger at /swagger-ui.html)
cd backend && mvn spring-boot:run

# 3. Frontend (http://localhost:5173, proxies /api to :8080)
cd frontend && npm install && npm run dev
```

Open http://localhost:5173, choose **Create an account**, and a workspace is created with you as Admin.

Each company registers its own workspace; members belong to one company, and email addresses are unique across the application. Company data is scoped to its workspace. All companies use the same configured SMTP sender.
Use **Support** to send an issue email to techlink.connect@gmail.com using the configured SMTP account. The request includes the sender's name, email address, and company.

### Growth features

- Lead priority is a deterministic, explainable local score based on stage, contact details, deal value, and source verification. It is not a predictive AI model and sends no lead data to an AI provider.
- Import authorized business/lead records with `source` and optional `source_url`. Imported records start **Unverified**. A team member can mark a record verified only after adding an HTTP(S) source URL; `www` addresses are saved with `https://`, and changing the URL resets verification.
- Set `SMTP_HOST`, `SMTP_FROM`, and optional SMTP credentials to enable manually triggered email. Lead email subjects use the current workspace company name; the sender address remains `SMTP_FROM`. Set `WHATSAPP_ACCESS_TOKEN`, `WHATSAPP_PHONE_NUMBER_ID`, and `WHATSAPP_API_VERSION` to enable WhatsApp Cloud API delivery using an approved template with one body variable. The app does not enforce consent; obtain any consent required by your provider and applicable law before sending. It stores delivery status, not message content.
- Due follow-ups create one in-app notification for each organization member. This does not send email or WhatsApp messages automatically.
- Set `PLATFORM_ADMIN_USER_ID` to the UUID of an existing trusted admin to enable the **All admins** view across workspaces. Access is checked against that account's ID and current admin role on every request; leaving it unset disables access. For local development, this can be placed in the gitignored `.env.platform.local` file in the project root. Configure the same value separately for each deployment.
- New company registrations send their company and initial admin details to `PLATFORM_ADMIN_NOTIFICATION_EMAIL` (default: `techlink.connect@gmail.com`) using the configured SMTP service after registration commits. Delivery failures are logged and do not block registration; failed notifications are not retried.
- Password reset uses single-use links that expire after 30 minutes. Configure SMTP and `LEADORA_APP_URL` (the web app URL) before requesting a reset.
- For Gmail, enable two-step verification and create an app password for `techlink.connect@gmail.com`. In the local `.env.local` or deployment environment, set `SMTP_HOST=smtp.gmail.com`, `SMTP_PORT=587`, `SMTP_STARTTLS=true`, `SMTP_USERNAME=techlink.connect@gmail.com`, `SMTP_FROM=techlink.connect@gmail.com`, and `SMTP_PASSWORD` to the app password (with or without the spaces shown by Google). Keep the password out of source control; use the public HTTPS frontend URL for `LEADORA_APP_URL` in production.
- Currency and IANA time zone are user preferences in Settings. Signup suggests a currency from the browser's region and a time zone from the device; users can change both before registering. Browser settings may not match the user's physical location. Existing preferences remain unchanged, and older API clients that omit both preferences retain USD and US Eastern defaults. The time-zone picker offers a short global list and preserves detected or previously saved zones. Deal values are displayed in the selected currency without conversion. The dashboard calculates “due today” in that user’s selected time zone.
- On the V3 migration, existing sessions will need to sign in again; deleted users, demoted admins, and password-reset sessions are invalidated immediately.
- The feature schemas are in `database/migrations/`; Flyway applies them. Point local development at a development database/Neon branch before starting a backend that will apply migrations; do not point a first run at production.

## Deploy (OCI low-memory VM)

Build the artifacts on a workstation rather than on the 1 GiB OCI VM:
```bash
mvn -f backend/pom.xml -DskipTests package
(cd frontend && npm install && npm run build)
```

Transfer the backend JAR, `frontend/dist`, and deployment config files to the VM. On the VM, create
`deployment/.env` from `.env.example` with the Neon credentials and a fresh JWT secret. Do not transfer
`.env.local` or commit either secret file. Then run:
```bash
cd deployment
docker compose -f docker-compose.yml -f docker-compose.oci.yml up -d --build
```

The OCI-specific Dockerfiles use those prebuilt artifacts and cap the Java heap for the small VM.
The deployment binds the UI to `127.0.0.1:8080` on the VM. Keep public ingress closed until a domain
and HTTPS certificate are configured; do not expose login over plain HTTP.

## API summary

| Area | Endpoints |
|---|---|
| Auth | `POST /api/auth/register`, `POST /api/auth/login`, `GET /api/auth/me`, `POST /api/auth/password-reset/request`, `POST /api/auth/password-reset/confirm`, `PATCH /api/auth/preferences` |
| Support | `POST /api/support` (authenticated issue email) |
| Team | `GET /api/users`, `POST /api/users`, `PATCH /api/users/{id}`, `DELETE /api/users/{id}`, `PATCH /api/organization` (admin mutations; organization updates rename the current workspace) |
| Leads | `GET /api/leads?q=&status=&verificationStatus=&page=&size=`, `POST /api/leads`, `GET/PUT/DELETE /api/leads/{id}`, `PATCH /api/leads/{id}/status`, `PATCH /api/leads/{id}/verification`, `GET /api/leads/{id}/score`, `POST /api/leads/import` (CSV), `GET /api/leads/{id}/follow-ups` |
| Follow-ups | `GET /api/follow-ups?filter=pending\|overdue\|completed`, `POST /api/follow-ups`, `PATCH /api/follow-ups/{id}/complete`, `PATCH /api/follow-ups/{id}/reopen`, `DELETE /api/follow-ups/{id}` |
| Messaging | `GET /api/messaging/config`, `GET /api/leads/{id}/messages`, `POST /api/leads/{id}/messages` (manual send; requires consent and provider configuration) |
| Notifications | `GET /api/notifications`, `PATCH /api/notifications/{id}/read` |
| Dashboard | `GET /api/dashboard` |

CSV import columns: `name` (required), `company`, `email`, `phone`, `source`, `source_url`, `value`, `status`, `notes`. Import never sets consent or marks a business verified.

## Notes

- Set a strong `LEADORA_JWT_SECRET` in production. The default in `application.yml` is for local use only.
