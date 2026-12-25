-- Accounts whose emails only differ by case have to be sorted out by hand: nothing is merged nor deleted.
DO $$
DECLARE
    conflicts text;
BEGIN
    SELECT string_agg(emails, ' ; ' ORDER BY emails)
    INTO conflicts
    FROM (
        SELECT string_agg(email || ' (id ' || id || ')', ', ' ORDER BY id) AS emails
        FROM users
        GROUP BY lower(email)
        HAVING count(*) > 1
    ) AS duplicates;

    IF conflicts IS NOT NULL THEN
        RAISE EXCEPTION 'Migration impossible, des comptes ont le même email à la casse près : %', conflicts
            USING HINT = 'Modifiez ou supprimez les comptes en trop, puis relancez l''application.';
    END IF;
END $$;

UPDATE users SET email = lower(email) WHERE email <> lower(email);

-- Together with the existing unique constraint, makes emails unique whatever their case
ALTER TABLE users ADD CONSTRAINT users_email_lowercase CHECK (email = lower(email));

ALTER TABLE users ADD COLUMN active boolean NOT NULL DEFAULT true;
