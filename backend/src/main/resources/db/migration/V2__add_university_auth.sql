ALTER TABLE universities ALTER COLUMN contact_email SET NOT NULL;
ALTER TABLE universities ADD CONSTRAINT uq_universities_contact_email UNIQUE (contact_email);
ALTER TABLE universities ADD COLUMN password_hash VARCHAR(255) NOT NULL;
