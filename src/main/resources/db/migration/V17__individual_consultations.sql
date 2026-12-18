-- Independent one-to-one BSO counselling sessions. Unlike events, the same
-- consultation type may be credited on several DIFFERENT dates.
-- No student data or existing coin grants are migrated or changed.
CREATE TABLE consultations (
    id BIGSERIAL PRIMARY KEY,
    student_pk BIGINT NOT NULL REFERENCES students(id),
    episode_id BIGINT NOT NULL REFERENCES enrollment_episodes(id),
    counseling_type VARCHAR(32) NOT NULL
       CHECK (counseling_type IN ('SCHOOL_OFFICE','AGENCY','JOBFUX')),
    occurred_on DATE NOT NULL,
    student_grade SMALLINT NOT NULL CHECK (student_grade BETWEEN 7 AND 13),
    coin_block VARCHAR(16) NOT NULL
       CHECK (coin_block IN ('SEK_I','OBERSTUFE')),
    coins NUMERIC(8,1) NOT NULL,
    recorded_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    recorded_by VARCHAR(64) NOT NULL,
    revoked_at TIMESTAMPTZ,
    revoked_by VARCHAR(64),
    revoke_reason VARCHAR(500),
    CONSTRAINT ck_consultation_fixed_coins CHECK (
        (counseling_type='SCHOOL_OFFICE' AND coins=0.5) OR
        (counseling_type='AGENCY' AND coins=1.0) OR
        (counseling_type='JOBFUX' AND coins=1.0)
    ),
    CONSTRAINT ck_consultation_revocation CHECK (
        (revoked_at IS NULL AND revoked_by IS NULL AND revoke_reason IS NULL) OR
        (revoked_at IS NOT NULL AND revoked_by IS NOT NULL AND revoke_reason IS NOT NULL)
    )
);
-- Prevent a double click/double entry on the same day. Later dates are allowed,
-- and corrected entries can be re-entered after an audited revocation.
CREATE UNIQUE INDEX uq_consultation_active_student_type_date
    ON consultations(student_pk,counseling_type,occurred_on)
    WHERE revoked_at IS NULL;
CREATE INDEX idx_consultations_student_episode_date
    ON consultations(student_pk,episode_id,occurred_on);
