# Database

PostgreSQL schema, versioned with Flyway. Migrations live here and are the single source of truth:
Maven copies `migrations/` into the backend jar (see `backend/pom.xml`), and Flyway applies them on startup.

Add a new change as `V2__describe_change.sql`. Never edit a migration that has already been applied.

Tables: `organizations`, `users`, `leads`, `follow_ups`. Every business row carries `organization_id`, and every query is scoped by it.
