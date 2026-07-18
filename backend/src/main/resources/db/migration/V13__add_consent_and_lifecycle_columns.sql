ALTER TABLE students ADD COLUMN consent_given_at TIMESTAMP NULL;
UPDATE students SET consent_given_at = created_at WHERE consent_given_at IS NULL;
ALTER TABLE students ALTER COLUMN consent_given_at SET NOT NULL;
ALTER TABLE students ADD COLUMN deleted_at TIMESTAMP NULL;
ALTER TABLE students ADD COLUMN session_invalidated_at TIMESTAMP NULL;

ALTER TABLE companies ADD COLUMN consent_given_at TIMESTAMP NULL;
UPDATE companies SET consent_given_at = created_at WHERE consent_given_at IS NULL;
ALTER TABLE companies ALTER COLUMN consent_given_at SET NOT NULL;
ALTER TABLE companies ADD COLUMN deleted_at TIMESTAMP NULL;
ALTER TABLE companies ADD COLUMN session_invalidated_at TIMESTAMP NULL;

ALTER TABLE universities ADD COLUMN consent_given_at TIMESTAMP NULL;
UPDATE universities SET consent_given_at = created_at WHERE consent_given_at IS NULL;
ALTER TABLE universities ALTER COLUMN consent_given_at SET NOT NULL;
ALTER TABLE universities ADD COLUMN deleted_at TIMESTAMP NULL;
ALTER TABLE universities ADD COLUMN session_invalidated_at TIMESTAMP NULL;

ALTER TABLE admins ADD COLUMN session_invalidated_at TIMESTAMP NULL;
