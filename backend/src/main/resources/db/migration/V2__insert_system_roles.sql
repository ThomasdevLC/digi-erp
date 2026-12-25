INSERT INTO roles (role_label)
VALUES ('ADMIN'), ('OP_COLIS'), ('OP_STOCK')
ON CONFLICT (role_label) DO NOTHING;
