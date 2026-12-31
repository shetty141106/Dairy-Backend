-- Branch managers are allowed to manage branch delivery runs.
-- The delivery-run controller permits BRANCH_MANAGER at the role level and
-- its generate/assign/dispatch/close actions additionally require DELIVERY_MANAGE.
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
JOIN permissions p ON p.code = 'DELIVERY_MANAGE'
WHERE r.code = 'BRANCH_MANAGER'
ON CONFLICT DO NOTHING;
