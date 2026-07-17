ALTER TABLE companies ADD COLUMN verification_token VARCHAR(255);
ALTER TABLE companies ADD COLUMN verification_token_expires_at TIMESTAMP;
ALTER TABLE companies ADD CONSTRAINT uq_companies_verification_token UNIQUE (verification_token);
