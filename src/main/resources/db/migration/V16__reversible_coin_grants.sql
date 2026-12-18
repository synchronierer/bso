-- Preserve the audit trail of erroneous event coin grants.
-- A revoked grant is never physically deleted; the same pupil/event may be
-- credited again after a correction, but only one live grant can exist.
ALTER TABLE coin_grants ADD COLUMN revoked_at TIMESTAMPTZ;
ALTER TABLE coin_grants ADD COLUMN revoked_by VARCHAR(64);
ALTER TABLE coin_grants ADD COLUMN revoke_reason VARCHAR(500);
ALTER TABLE coin_grants ADD CONSTRAINT ck_coin_grant_revocation_complete
 CHECK ((revoked_at IS NULL AND revoked_by IS NULL AND revoke_reason IS NULL)
     OR (revoked_at IS NOT NULL AND revoked_by IS NOT NULL AND revoke_reason IS NOT NULL));
ALTER TABLE coin_grants DROP CONSTRAINT IF EXISTS coin_grants_student_pk_event_id_key;
CREATE UNIQUE INDEX uq_coin_grants_active_student_event
 ON coin_grants(student_pk,event_id) WHERE revoked_at IS NULL;
CREATE INDEX idx_coin_grants_revoked_at ON coin_grants(revoked_at);
