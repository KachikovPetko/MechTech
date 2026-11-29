-- Колоната version (оптимистично заключване) не трябва да е NULL,
-- иначе Hibernate не може да обнови запис, вкаран директно в базата.
UPDATE repair_order SET version = 0 WHERE version IS NULL;
ALTER TABLE repair_order ALTER COLUMN version SET DEFAULT 0;
ALTER TABLE repair_order ALTER COLUMN version SET NOT NULL;

UPDATE part SET version = 0 WHERE version IS NULL;
ALTER TABLE part ALTER COLUMN version SET DEFAULT 0;
ALTER TABLE part ALTER COLUMN version SET NOT NULL;
