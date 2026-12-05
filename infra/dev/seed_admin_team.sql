-- A team for trying the admin panel on a development machine, where ADMIN_DEV_LOGIN lets
-- a member sign in by e-mail alone. One member for each role. Safe to run again.
INSERT INTO admin_members (email, name, note, role, created_at)
VALUES ('owner@deshbujhi.test', 'Owner A', 'Owns the project', 'owner', now()),
       ('editor@deshbujhi.test', 'Editor S', 'Writes questions', 'editor', now()),
       ('reviewer@deshbujhi.test', 'Reviewer R', 'Checks questions', 'reviewer', now()),
       ('lawyer@deshbujhi.test', 'Lawyer L', 'Part-time legal check', 'reviewer', now()),
       ('support@deshbujhi.test', 'Support M', 'Player support', 'support', now())
ON CONFLICT DO NOTHING;
