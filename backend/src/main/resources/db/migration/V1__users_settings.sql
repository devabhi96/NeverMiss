CREATE EXTENSION IF NOT EXISTS citext;

CREATE TABLE users (
    id                         uuid PRIMARY KEY,
    google_sub                 text NOT NULL UNIQUE,
    email                      citext NOT NULL UNIQUE,
    display_name               text,
    status                     text NOT NULL DEFAULT 'ACTIVE'
                               CHECK (status IN ('ACTIVE', 'DELETION_SCHEDULED')),
    deletion_scheduled_at      timestamptz,
    llm_disclosure_accepted_at timestamptz,
    llm_disclosure_version     text,
    created_at                 timestamptz NOT NULL DEFAULT now(),
    updated_at                 timestamptz NOT NULL DEFAULT now()
);

CREATE TABLE user_settings (
    user_id                  uuid PRIMARY KEY REFERENCES users (id) ON DELETE CASCADE,
    time_zone                text NOT NULL DEFAULT 'UTC',
    default_tone             text NOT NULL DEFAULT 'NEUTRAL'
                             CHECK (default_tone IN ('FORMAL', 'FRIENDLY', 'CONCISE', 'NEUTRAL')),
    body_retention_days      int NOT NULL DEFAULT 30
                             CHECK (body_retention_days BETWEEN 1 AND 365),
    task_done_retention_days int NOT NULL DEFAULT 180,
    analysis_enabled         boolean NOT NULL DEFAULT true,
    created_at               timestamptz NOT NULL DEFAULT now(),
    updated_at               timestamptz NOT NULL DEFAULT now()
);