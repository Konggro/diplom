-- Ажил олгогч байгууллагын үнэлгээний системийн өгөгдлийн сангийн схем (10 хүснэгт).
-- reviews, salary_reports, interview_experiences нь users-тэй гадаад түлхүүрээр холбогдохгүй:
-- зохиогчийг author_key = HMAC(user_id, company_id) утгаар ялгана.

CREATE TABLE companies (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    slug            TEXT NOT NULL UNIQUE,
    name            TEXT NOT NULL,
    register_number TEXT UNIQUE,
    industry        TEXT NOT NULL,
    location        TEXT NOT NULL,
    size            TEXT,
    description     TEXT,
    logo_url        TEXT,
    website         TEXT,
    email_domain    TEXT,
    is_active       BOOLEAN NOT NULL DEFAULT TRUE,
    is_verified     BOOLEAN NOT NULL DEFAULT FALSE,
    overall_score   DOUBLE PRECISION,
    review_count    INTEGER NOT NULL DEFAULT 0,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX companies_name_idx ON companies (name);

CREATE TABLE users (
    id           UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    phone_hash   TEXT NOT NULL UNIQUE,
    phone_last4  TEXT,
    display_name TEXT,
    role         VARCHAR(16) NOT NULL DEFAULT 'USER' CHECK (role IN ('USER', 'COMPANY_REP', 'ADMIN')),
    company_id   UUID REFERENCES companies (id) ON DELETE SET NULL,
    is_blocked   BOOLEAN NOT NULL DEFAULT FALSE,
    created_at   TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE criteria (
    id               UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    code             TEXT NOT NULL UNIQUE,
    key              TEXT NOT NULL UNIQUE,
    name             TEXT NOT NULL,
    sort_order       INTEGER NOT NULL,
    weight           DOUBLE PRECISION NOT NULL,
    ideal_value      DOUBLE PRECISION NOT NULL DEFAULT 5,
    anti_ideal_value DOUBLE PRECISION NOT NULL DEFAULT 1,
    pairwise         DOUBLE PRECISION[]
);

CREATE TABLE reviews (
    id                UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    company_id        UUID NOT NULL REFERENCES companies (id) ON DELETE CASCADE,
    author_key        TEXT NOT NULL,
    job_title         TEXT NOT NULL,
    employment_status VARCHAR(16) NOT NULL CHECK (employment_status IN ('CURRENT', 'FORMER')),
    pros              TEXT NOT NULL,
    cons              TEXT NOT NULL,
    is_anonymous      BOOLEAN NOT NULL DEFAULT TRUE,
    author_name       TEXT,
    status            VARCHAR(16) NOT NULL DEFAULT 'PUBLISHED' CHECK (status IN ('PUBLISHED', 'DISPUTED', 'INVALID', 'ARCHIVED')),
    flag_reason       TEXT,
    created_at        TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at        TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX reviews_company_status_idx ON reviews (company_id, status);
CREATE INDEX reviews_author_key_idx ON reviews (author_key);

CREATE TABLE review_ratings (
    review_id    UUID NOT NULL REFERENCES reviews (id) ON DELETE CASCADE,
    criterion_id UUID NOT NULL REFERENCES criteria (id) ON DELETE CASCADE,
    stars        INTEGER NOT NULL CHECK (stars BETWEEN 1 AND 5),
    PRIMARY KEY (review_id, criterion_id)
);

CREATE TABLE salary_reports (
    id                 UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    company_id         UUID NOT NULL REFERENCES companies (id) ON DELETE CASCADE,
    author_key         TEXT NOT NULL,
    job_category       TEXT NOT NULL,
    monthly_salary     INTEGER NOT NULL,
    experience         TEXT NOT NULL,
    contract_type      VARCHAR(16) NOT NULL CHECK (contract_type IN ('PERMANENT', 'FIXED_TERM', 'PROBATION', 'INTERNSHIP')),
    contract_months    INTEGER,
    probation_months   INTEGER,
    has_penalty_clause BOOLEAN NOT NULL DEFAULT FALSE,
    extra_duties       TEXT,
    status             VARCHAR(16) NOT NULL DEFAULT 'PUBLISHED' CHECK (status IN ('PUBLISHED', 'DISPUTED', 'INVALID', 'ARCHIVED')),
    flag_reason        TEXT,
    created_at         TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX salary_reports_company_status_idx ON salary_reports (company_id, status);
CREATE INDEX salary_reports_author_key_idx ON salary_reports (author_key);

CREATE TABLE interview_experiences (
    id           UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    company_id   UUID NOT NULL REFERENCES companies (id) ON DELETE CASCADE,
    author_key   TEXT NOT NULL,
    position     TEXT NOT NULL,
    stages       TEXT NOT NULL,
    questions    TEXT NOT NULL,
    difficulty   INTEGER NOT NULL CHECK (difficulty BETWEEN 1 AND 5),
    result       VARCHAR(16) NOT NULL CHECK (result IN ('OFFER', 'REJECTED', 'NO_RESPONSE')),
    is_anonymous BOOLEAN NOT NULL DEFAULT TRUE,
    author_name  TEXT,
    status       VARCHAR(16) NOT NULL DEFAULT 'PUBLISHED' CHECK (status IN ('PUBLISHED', 'DISPUTED', 'INVALID', 'ARCHIVED')),
    flag_reason  TEXT,
    created_at   TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX interview_company_status_idx ON interview_experiences (company_id, status);
CREATE INDEX interview_author_key_idx ON interview_experiences (author_key);

CREATE TABLE company_responses (
    id         UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    review_id  UUID NOT NULL UNIQUE REFERENCES reviews (id) ON DELETE CASCADE,
    company_id UUID NOT NULL REFERENCES companies (id) ON DELETE CASCADE,
    user_id    UUID REFERENCES users (id) ON DELETE SET NULL,
    body       TEXT NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE company_requests (
    id                 UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id            UUID REFERENCES users (id) ON DELETE SET NULL,
    company_id         UUID REFERENCES companies (id) ON DELETE SET NULL,
    company_name       TEXT NOT NULL,
    register_number    TEXT NOT NULL,
    industry           TEXT NOT NULL,
    location           TEXT NOT NULL,
    website            TEXT,
    official_email     TEXT NOT NULL,
    email_verified     BOOLEAN NOT NULL DEFAULT FALSE,
    registry_issued_at TIMESTAMPTZ NOT NULL,
    registry_doc_path  TEXT,
    auth_doc_type      VARCHAR(24) NOT NULL CHECK (auth_doc_type IN ('ID_CARD', 'POWER_OF_ATTORNEY')),
    auth_doc_path      TEXT,
    status             VARCHAR(16) NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING', 'APPROVED', 'REJECTED')),
    reject_reason      TEXT,
    decided_at         TIMESTAMPTZ,
    created_at         TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX company_requests_status_idx ON company_requests (status);

CREATE TABLE banned_words (
    id         UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    word       TEXT NOT NULL UNIQUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);
