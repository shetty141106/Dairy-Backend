-- Basic non-privileged role used for newly registered staff accounts.
INSERT INTO roles (code, name)
VALUES ('STAFF', 'Staff')
ON CONFLICT (code) DO NOTHING;
