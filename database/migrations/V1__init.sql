-- LeadOra initial schema (single source of truth; Flyway reads this folder)
CREATE TABLE organizations (
    id          UUID PRIMARY KEY,
    name        VARCHAR(200) NOT NULL,
    created_at  TIMESTAMP WITH TIME ZONE  NOT NULL DEFAULT now()
);

CREATE TABLE users (
    id               UUID PRIMARY KEY,
    organization_id  UUID         NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    name             VARCHAR(200) NOT NULL,
    email            VARCHAR(255) NOT NULL UNIQUE,
    password_hash    VARCHAR(100) NOT NULL,
    role             VARCHAR(20)  NOT NULL,
    created_at       TIMESTAMP WITH TIME ZONE  NOT NULL DEFAULT now()
);
CREATE INDEX idx_users_org ON users(organization_id);

CREATE TABLE leads (
    id               UUID PRIMARY KEY,
    organization_id  UUID         NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    name             VARCHAR(200) NOT NULL,
    company          VARCHAR(200),
    email            VARCHAR(255),
    phone            VARCHAR(50),
    source           VARCHAR(100),
    status           VARCHAR(20)  NOT NULL DEFAULT 'NEW',
    "value"          NUMERIC(14,2),
    notes            TEXT,
    created_at       TIMESTAMP WITH TIME ZONE  NOT NULL DEFAULT now(),
    updated_at       TIMESTAMP WITH TIME ZONE  NOT NULL DEFAULT now()
);
CREATE INDEX idx_leads_org_status ON leads(organization_id, status);
CREATE INDEX idx_leads_org_created ON leads(organization_id, created_at DESC);

CREATE TABLE follow_ups (
    id               UUID PRIMARY KEY,
    organization_id  UUID         NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    lead_id          UUID         NOT NULL REFERENCES leads(id) ON DELETE CASCADE,
    title            VARCHAR(300) NOT NULL,
    due_at           TIMESTAMP WITH TIME ZONE  NOT NULL,
    completed        BOOLEAN      NOT NULL DEFAULT FALSE,
    completed_at     TIMESTAMP WITH TIME ZONE,
    created_at       TIMESTAMP WITH TIME ZONE  NOT NULL DEFAULT now()
);
CREATE INDEX idx_followups_org_due ON follow_ups(organization_id, completed, due_at);
CREATE INDEX idx_followups_lead ON follow_ups(lead_id);
