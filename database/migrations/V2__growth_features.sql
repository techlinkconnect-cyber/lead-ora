ALTER TABLE leads
    ADD COLUMN source_url VARCHAR(1000),
    ADD COLUMN verification_status VARCHAR(20) NOT NULL DEFAULT 'UNVERIFIED',
    ADD COLUMN verified_at TIMESTAMP WITH TIME ZONE,
    ADD COLUMN verified_by UUID REFERENCES users(id) ON DELETE SET NULL,
    ADD COLUMN verification_notes TEXT,
    ADD COLUMN email_opt_in BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN email_opt_in_at TIMESTAMP WITH TIME ZONE,
    ADD COLUMN whatsapp_opt_in BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN whatsapp_opt_in_at TIMESTAMP WITH TIME ZONE;

CREATE INDEX idx_leads_org_verification ON leads(organization_id, verification_status);

ALTER TABLE follow_ups
    ADD COLUMN reminder_dispatched_at TIMESTAMP WITH TIME ZONE;

CREATE TABLE in_app_notifications (
    id               UUID PRIMARY KEY,
    organization_id  UUID NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    user_id          UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    follow_up_id     UUID NOT NULL REFERENCES follow_ups(id) ON DELETE CASCADE,
    title            VARCHAR(300) NOT NULL,
    created_at       TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now(),
    read_at          TIMESTAMP WITH TIME ZONE,
    CONSTRAINT uq_in_app_notification_user_followup UNIQUE (user_id, follow_up_id)
);
CREATE INDEX idx_in_app_notifications_user_created ON in_app_notifications(user_id, created_at DESC);

CREATE TABLE outbound_messages (
    id                  UUID PRIMARY KEY,
    organization_id     UUID NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    lead_id             UUID NOT NULL REFERENCES leads(id) ON DELETE CASCADE,
    actor_user_id       UUID REFERENCES users(id) ON DELETE SET NULL,
    channel             VARCHAR(20) NOT NULL,
    status              VARCHAR(20) NOT NULL,
    provider_message_id VARCHAR(300),
    error_code          VARCHAR(80),
    created_at          TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now()
);
CREATE INDEX idx_outbound_messages_org_lead_created ON outbound_messages(organization_id, lead_id, created_at DESC);
