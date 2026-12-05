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
| 1 | Follow-up reminders (tasks, due dates, overdue) | Built (in-app; no email/WhatsApp push yet) |
| 1 | Sales pipeline (drag-and-drop board) | Built |
| Foundation | Auth, organizations, roles (Admin/Member) | Built. Password reset not yet (needs email, Phase 2) |
| 2 | WhatsApp and email integration | Not started |
| 2 | AI lead scoring | Not started |
| 2 | Automated follow-ups | Not started |
| 3 | Lead discovery, verified business database | Not started |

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

## Deploy (OCI Ampere A1 / Ubuntu)

```bash
cd deployment
cp .env.example .env        # set DB_PASSWORD and JWT_SECRET
docker compose up -d --build
```

All images are multi-arch, so they build natively on ARM64. For HTTPS, issue a certificate with
`certbot certonly --standalone -d YOUR_DOMAIN` (stop port 80 first), then use `nginx-ssl.conf.example` as `nginx.conf`.
Open ports 80 and 443 in the OCI security list and the VM firewall. Point Cloudflare DNS at the VM.

## API summary

| Area | Endpoints |
|---|---|
| Auth | `POST /api/auth/register`, `POST /api/auth/login`, `GET /api/auth/me` |
| Team | `GET /api/users`, `POST /api/users` (admin) |
| Leads | `GET /api/leads?q=&status=&page=&size=`, `POST /api/leads`, `GET/PUT/DELETE /api/leads/{id}`, `PATCH /api/leads/{id}/status`, `POST /api/leads/import` (CSV), `GET /api/leads/{id}/follow-ups` |
| Follow-ups | `GET /api/follow-ups?filter=pending\|overdue\|completed`, `POST /api/follow-ups`, `PATCH /api/follow-ups/{id}/complete`, `PATCH /api/follow-ups/{id}/reopen`, `DELETE /api/follow-ups/{id}` |
| Dashboard | `GET /api/dashboard` |

CSV import columns: `name` (required), `company`, `email`, `phone`, `source`, `value`, `status`, `notes`.

## Notes

- Currency is shown in INR (`frontend/src/utils/format.ts`); the "due today" window uses `LEADORA_TIMEZONE` (default Asia/Kolkata).
- Set a strong `LEADORA_JWT_SECRET` in production. The default in `application.yml` is for local use only.
