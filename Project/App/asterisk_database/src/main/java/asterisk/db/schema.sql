CREATE TABLE IF NOT EXISTS users (
    id BIGSERIAL PRIMARY KEY,
    username VARCHAR(64) NOT NULL UNIQUE,
    first_name VARCHAR(100) NOT NULL DEFAULT '',
    last_name VARCHAR(100) NOT NULL DEFAULT '',
    extension VARCHAR(20) NOT NULL UNIQUE,
    sip_password VARCHAR(128) NOT NULL,
    display_name VARCHAR(200) NOT NULL,
    enabled BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE TABLE IF NOT EXISTS ps_aors (
    id VARCHAR(128) PRIMARY KEY,
    max_contacts INTEGER DEFAULT 1,
    remove_existing VARCHAR(10) DEFAULT 'yes'
);

CREATE TABLE IF NOT EXISTS ps_auths (
    id VARCHAR(128) PRIMARY KEY,
    auth_type VARCHAR(32) NOT NULL,
    username VARCHAR(128) NOT NULL,
    password VARCHAR(256) NOT NULL,
    realm VARCHAR(128) DEFAULT 'asterisk'
);

CREATE TABLE IF NOT EXISTS ps_endpoints (
    id VARCHAR(128) PRIMARY KEY,
    transport VARCHAR(128),
    aors VARCHAR(200),
    auth VARCHAR(200),
    context VARCHAR(128),
    disallow VARCHAR(128),
    allow VARCHAR(200),
    callerid VARCHAR(200)
);

CREATE INDEX IF NOT EXISTS idx_users_extension ON users(extension);