-- Tokens carry this number: increasing it makes every token already issued to the account invalid for good
ALTER TABLE users ADD COLUMN token_version integer NOT NULL DEFAULT 0;
