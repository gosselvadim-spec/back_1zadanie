CREATE TABLE users (
    id BIGSERIAL PRIMARY KEY,
    username VARCHAR(255) NOT NULL UNIQUE,
    password VARCHAR(255) NOT NULL,
    role VARCHAR(50) NOT NULL DEFAULT 'USER'
);

INSERT INTO users (username, password, role)
VALUES ('admin', '$2a$10$7EqJtq98hPqEX7fNZaFWoOaYg4.5V8m8qYqW5o7Yh7x5pXq4kqK6e', 'ADMIN');
