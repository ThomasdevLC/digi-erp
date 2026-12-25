-- One system role is missing on purpose: the migration has to add it and keep the others untouched
INSERT INTO roles (role_label) VALUES ('ADMIN'), ('OP_COLIS'), ('AUDITEUR');
INSERT INTO users (email, firstname, lastname, password) VALUES
    ('alice@example.com', 'Alice', 'Admin', 'hash-alice'),
    ('bob@example.com', 'Bob', 'Colis', 'hash-bob');
INSERT INTO user_roles (user_id, role_id) VALUES (1, 1), (2, 2), (2, 3);
