-- Keep the delivery-management authority aligned with every role allowed
-- by the admin delivery controller. This also repairs existing databases
-- where the original seed mapping is incomplete.
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
JOIN permissions p ON p.code = 'DELIVERY_MANAGE'
WHERE r.code IN ('OWNER', 'ADMIN', 'BRANCH_MANAGER')
ON CONFLICT DO NOTHING;
