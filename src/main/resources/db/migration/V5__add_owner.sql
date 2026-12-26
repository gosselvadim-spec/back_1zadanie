ALTER TABLE chefs ADD COLUMN user_id BIGINT;
ALTER TABLE dishes ADD COLUMN user_id BIGINT;

UPDATE chefs SET user_id = (SELECT id FROM users ORDER BY id LIMIT 1) WHERE user_id IS NULL;
UPDATE dishes SET user_id = (SELECT id FROM users ORDER BY id LIMIT 1) WHERE user_id IS NULL;

ALTER TABLE chefs ALTER COLUMN user_id SET NOT NULL;
ALTER TABLE dishes ALTER COLUMN user_id SET NOT NULL;

ALTER TABLE chefs
ADD CONSTRAINT fk_chefs_user FOREIGN KEY (user_id) REFERENCES users(id);

ALTER TABLE dishes
ADD CONSTRAINT fk_dishes_user FOREIGN KEY (user_id) REFERENCES users(id);