CREATE TABLE connected_accounts (
    id                      uuid PRIMARY KEY,
    user_id                 uuid NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    google_email            citext NOT NULL,
    status                  text NOT NULL DEFAULT 'ACTIVE'
                            CHECK (status IN ('ACTIVE', 'NEEDS_REAUTH', 'DISCONNECTED')),
    scopes                  text NOT NULL,
    refresh_token_encrypted bytea,
    created_at              timestamptz NOT NULL DEFAULT now(),
    updated_at              timestamptz NOT NULL DEFAULT now(),
    UNIQUE (user_id, google_email),
    UNIQUE (id, user_id)
);

CREATE TABLE sync_states (
    account_id      uuid PRIMARY KEY REFERENCES connected_accounts (id) ON DELETE CASCADE,
    history_id      text,
    lease_until     timestamptz NOT NULL DEFAULT '-infinity',
    next_sync_at    timestamptz NOT NULL DEFAULT now(),
    backoff_seconds int NOT NULL DEFAULT 0,
    created_at      timestamptz NOT NULL DEFAULT now(),
    updated_at      timestamptz NOT NULL DEFAULT now()
);