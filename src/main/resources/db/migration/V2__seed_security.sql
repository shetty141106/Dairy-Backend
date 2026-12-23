INSERT INTO roles (code, name) VALUES
                                   ('OWNER', 'Owner'),
                                   ('ADMIN', 'Admin Staff'),
                                   ('BRANCH_MANAGER', 'Branch Manager'),
                                   ('DELIVERY_PARTNER', 'Delivery Partner'),
                                   ('CUSTOMER', 'Customer'),
                                   ('SUPPLIER', 'Supplier')
    ON CONFLICT (code) DO NOTHING;

INSERT INTO permissions (code, module) VALUES
                                           ('ORDER_WRITE', 'ORDER'),
                                           ('STOCK_ADJUST', 'INVENTORY'),
                                           ('REFUND_CREATE', 'BILLING'),
                                           ('PRODUCT_WRITE', 'PRODUCT'),
                                           ('CUSTOMER_WRITE', 'CUSTOMER'),
                                           ('DELIVERY_MANAGE', 'DELIVERY')
    ON CONFLICT (code) DO NOTHING;

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r CROSS JOIN permissions p
WHERE r.code = 'OWNER'
    ON CONFLICT DO NOTHING;

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r JOIN permissions p
                                    ON p.code IN ('ORDER_WRITE', 'STOCK_ADJUST', 'PRODUCT_WRITE', 'CUSTOMER_WRITE', 'DELIVERY_MANAGE')
WHERE r.code = 'ADMIN'
    ON CONFLICT DO NOTHING;