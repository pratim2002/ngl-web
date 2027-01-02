-- Keeps updated_at current on every update, whatever the code does.
CREATE FUNCTION set_updated_at() RETURNS TRIGGER
    LANGUAGE plpgsql
    AS $$
BEGIN
    NEW.updated_at := now();
    RETURN NEW;
END
$$;

-- The two founders. Anyone not listed here is refused at login.
-- Emails are stored lowercase; login lowercases once before looking one up.
CREATE TABLE reviewers (
    id            BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    email         TEXT NOT NULL UNIQUE CHECK (email = lower(email)),
    display_name  TEXT NOT NULL,
    active        BOOLEAN NOT NULL DEFAULT TRUE,
    created_at    TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- Human-readable references like NGL-000001.
CREATE SEQUENCE entry_ref_seq;

-- Pads to at least six digits but never cuts digits off, so 1000000 becomes NGL-1000000.
CREATE FUNCTION entry_ref(n BIGINT) RETURNS TEXT
    LANGUAGE sql IMMUTABLE STRICT
    AS $$ SELECT 'NGL-' || lpad(n::text, greatest(6, length(n::text)), '0') $$;

-- One row per audition entry.
CREATE TABLE entries (
    id                         UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    ref                        TEXT NOT NULL UNIQUE
                               DEFAULT entry_ref(nextval('entry_ref_seq')),
    season                     TEXT NOT NULL,
    full_name                  TEXT NOT NULL CHECK (char_length(btrim(full_name)) BETWEEN 2 AND 80),
    phone_e164                 TEXT NOT NULL CHECK (phone_e164 ~ '^\+[1-9][0-9]{6,14}$'),
    email                      TEXT CHECK (char_length(email) <= 254) CHECK (email = lower(email)),
    country                    TEXT NOT NULL CHECK (char_length(btrim(country)) BETWEEN 2 AND 60),
    city                       TEXT NOT NULL CHECK (char_length(btrim(city)) BETWEEN 1 AND 80),
    category                   TEXT NOT NULL CHECK (category IN (
                                   'standup', 'music', 'dance', 'rap_spoken_word',
                                   'magic', 'impressions', 'odd_skills', 'other')),
    video_url                  TEXT NOT NULL CHECK (char_length(video_url) <= 500),
    video_host                 TEXT NOT NULL CHECK (video_host IN ('youtube', 'instagram', 'tiktok', 'facebook')),
    video_id                   TEXT NOT NULL CHECK (char_length(video_id) <= 100),
    social_handle              TEXT CHECK (char_length(social_handle) <= 60),
    act_description            TEXT NOT NULL CHECK (char_length(act_description) <= 400),
    live_experience            TEXT NOT NULL CHECK (live_experience IN ('never', 'few', 'regularly', 'professional')),
    is_18_plus                 BOOLEAN NOT NULL,
    consent_original_material  BOOLEAN NOT NULL,
    consent_filming            BOOLEAN NOT NULL,
    consent_contact            BOOLEAN NOT NULL,
    terms_version              TEXT NOT NULL,
    terms_accepted_at          TIMESTAMPTZ NOT NULL,
    ip_hash                    TEXT,
    idempotency_key            UUID NOT NULL UNIQUE,
    stage                      TEXT NOT NULL DEFAULT 'NEW'
                               CHECK (stage IN ('NEW', 'SCREENED', 'MAYBE', 'SHORTLIST', 'REJECTED')),
    version                    BIGINT NOT NULL DEFAULT 0,
    created_at                 TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at                 TIMESTAMPTZ NOT NULL DEFAULT now(),

    -- A row without all four consents cannot exist, whatever the code does.
    CONSTRAINT entries_all_consents_given
        CHECK (is_18_plus AND consent_original_material AND consent_filming AND consent_contact),
    -- One entry per phone number per season. This is what stops duplicates.
    CONSTRAINT entries_one_per_phone_per_season UNIQUE (season, phone_e164)
);

CREATE INDEX entries_by_stage ON entries (season, stage, created_at DESC, id);
CREATE INDEX entries_by_date  ON entries (season, created_at DESC, id);

-- Each founder's Reject / Maybe / Shortlist call. One row per founder per entry.
CREATE TABLE founder_calls (
    entry_id     UUID   NOT NULL REFERENCES entries (id) ON DELETE CASCADE,
    reviewer_id  BIGINT NOT NULL REFERENCES reviewers (id),
    decision     TEXT   NOT NULL CHECK (decision IN ('REJECTED', 'MAYBE', 'SHORTLIST')),
    updated_at   TIMESTAMPTZ NOT NULL DEFAULT now(),
    PRIMARY KEY (entry_id, reviewer_id)
);

-- Each founder's scorecard. Blank until scored; 1 to 5 once scored.
CREATE TABLE scores (
    entry_id        UUID   NOT NULL REFERENCES entries (id) ON DELETE CASCADE,
    reviewer_id     BIGINT NOT NULL REFERENCES reviewers (id),
    stage_presence  SMALLINT CHECK (stage_presence BETWEEN 1 AND 5),
    originality     SMALLINT CHECK (originality BETWEEN 1 AND 5),
    av_quality      SMALLINT CHECK (av_quality BETWEEN 1 AND 5),
    fits_slot       SMALLINT CHECK (fits_slot BETWEEN 1 AND 5),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    PRIMARY KEY (entry_id, reviewer_id)
);

-- Each founder's note on an entry.
CREATE TABLE notes (
    entry_id     UUID   NOT NULL REFERENCES entries (id) ON DELETE CASCADE,
    reviewer_id  BIGINT NOT NULL REFERENCES reviewers (id),
    body         TEXT   NOT NULL CHECK (char_length(body) <= 2000),
    updated_at   TIMESTAMPTZ NOT NULL DEFAULT now(),
    PRIMARY KEY (entry_id, reviewer_id)
);

-- Every decision, change and phone-number reveal. Rows are only ever added.
-- entry_ref keeps the NGL reference after an entry is deleted and entry_id is cleared.
-- detail must never contain personal data such as phone numbers or emails.
CREATE TABLE audit_events (
    id           BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    entry_id     UUID REFERENCES entries (id) ON DELETE SET NULL,
    entry_ref    TEXT,
    actor_id     BIGINT REFERENCES reviewers (id),
    action       TEXT NOT NULL,
    detail       JSONB,
    created_at   TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX audit_events_by_entry ON audit_events (entry_id);

-- Attach set_updated_at() to every table with an updated_at column.
CREATE TRIGGER entries_set_updated_at       BEFORE UPDATE ON entries       FOR EACH ROW EXECUTE FUNCTION set_updated_at();
CREATE TRIGGER founder_calls_set_updated_at BEFORE UPDATE ON founder_calls FOR EACH ROW EXECUTE FUNCTION set_updated_at();
CREATE TRIGGER scores_set_updated_at        BEFORE UPDATE ON scores        FOR EACH ROW EXECUTE FUNCTION set_updated_at();
CREATE TRIGGER notes_set_updated_at         BEFORE UPDATE ON notes         FOR EACH ROW EXECUTE FUNCTION set_updated_at();
