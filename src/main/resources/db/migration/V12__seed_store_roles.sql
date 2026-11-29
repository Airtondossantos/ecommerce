INSERT INTO roles (id, name, description)
VALUES
    ('00000000-0000-0000-0000-000000000001', 'CUSTOMER', 'Cliente da loja'),
    ('00000000-0000-0000-0000-000000000002', 'STORE_STAFF', 'Equipe operacional da loja'),
    ('00000000-0000-0000-0000-000000000003', 'STORE_MANAGER', 'Gerente da loja'),
    ('00000000-0000-0000-0000-000000000004', 'STORE_ADMIN', 'Administrador da loja');

INSERT INTO user_roles (user_id, role_id)
SELECT users.id, roles.id
FROM users
JOIN roles ON roles.name = 'CUSTOMER'
WHERE NOT EXISTS (
    SELECT 1
    FROM user_roles
    WHERE user_roles.user_id = users.id
);
