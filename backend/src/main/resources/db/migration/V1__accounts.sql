CREATE TABLE tracker_account (
    username varchar(48) PRIMARY KEY,
    password_hash text NOT NULL,
    snapshot jsonb,
    revision bigint NOT NULL DEFAULT 0
);
