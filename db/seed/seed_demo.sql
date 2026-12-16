-- Idempotent demo data seeder for Gym CRM (PostgreSQL)
-- Safe to run multiple times or from different machines: inserts only once (ON CONFLICT DO NOTHING).
-- Kept outside db/migration so it does not pollute H2 tests.

BEGIN;

-- 1. Trainer users (3): Sebastian, Robinson and Manuel
INSERT INTO users (first_name, last_name, username, password, is_active) VALUES
    ('Sebastian', 'Bejarano', 'Sebastian.Bejarano', 'Trainer123', TRUE),
    ('Robinson',  'Gomez',  'Robinson.Gomez',   'Trainer123', TRUE),
    ('Manuel',    'Rojas',  'Manuel.Rojas',     'Trainer123', TRUE)
ON CONFLICT (username) DO NOTHING;

-- 2. Trainee users (4): Juanes, Antonio, Deiby and Mateo
INSERT INTO users (first_name, last_name, username, password, is_active) VALUES
    ('Juanes',  'Valencia', 'Juanes.Valencia', 'Trainee123', TRUE),
    ('Antonio', 'Perez',    'Antonio.Perez',   'Trainee123', TRUE),
    ('Deiby',   'Lopez',    'Deiby.Lopez',     'Trainee123', TRUE),
    ('Mateo',   'Ramirez',  'Mateo.Ramirez',   'Trainee123', TRUE)
ON CONFLICT (username) DO NOTHING;

-- 3. Trainers (linked to users and training_type)
INSERT INTO trainer (specialization_id, user_id)
SELECT tt.id, u.id
FROM users u
JOIN training_type tt ON tt.name = 'STRENGTH'
WHERE u.username = 'Sebastian.Bejarano'
ON CONFLICT (user_id) DO NOTHING;

INSERT INTO trainer (specialization_id, user_id)
SELECT tt.id, u.id
FROM users u
JOIN training_type tt ON tt.name = 'CARDIO'
WHERE u.username = 'Robinson.Gomez'
ON CONFLICT (user_id) DO NOTHING;

INSERT INTO trainer (specialization_id, user_id)
SELECT tt.id, u.id
FROM users u
JOIN training_type tt ON tt.name = 'YOGA'
WHERE u.username = 'Manuel.Rojas'
ON CONFLICT (user_id) DO NOTHING;

-- 4. Trainees (linked to users)
INSERT INTO trainee (date_of_birth, address, user_id)
SELECT DATE '1999-04-12', 'Calle 10 #20-30', u.id
FROM users u WHERE u.username = 'Juanes.Valencia'
ON CONFLICT (user_id) DO NOTHING;

INSERT INTO trainee (date_of_birth, address, user_id)
SELECT DATE '1997-08-25', 'Carrera 15 #45-12', u.id
FROM users u WHERE u.username = 'Antonio.Perez'
ON CONFLICT (user_id) DO NOTHING;

INSERT INTO trainee (date_of_birth, address, user_id)
SELECT DATE '1996-11-03', 'Avenida 80 #12-05', u.id
FROM users u WHERE u.username = 'Deiby.Lopez'
ON CONFLICT (user_id) DO NOTHING;

INSERT INTO trainee (date_of_birth, address, user_id)
SELECT DATE '2000-02-19', 'Calle 50 #30-18', u.id
FROM users u WHERE u.username = 'Mateo.Ramirez'
ON CONFLICT (user_id) DO NOTHING;

-- 5. Many-to-many trainee_trainer relationship
INSERT INTO trainee_trainer (trainee_id, trainer_id)
SELECT te.id, tr.id
FROM trainee te
JOIN users ue ON ue.id = te.user_id
JOIN trainer tr ON TRUE
JOIN users ur ON ur.id = tr.user_id
WHERE (ue.username = 'Juanes.Valencia' AND ur.username IN ('Sebastian.Bejarano', 'Robinson.Gomez'))
   OR (ue.username = 'Antonio.Perez'   AND ur.username = 'Sebastian.Bejarano')
   OR (ue.username = 'Deiby.Lopez'     AND ur.username = 'Manuel.Rojas')
   OR (ue.username = 'Mateo.Ramirez'   AND ur.username = 'Robinson.Gomez')
ON CONFLICT DO NOTHING;

-- 6. Sample trainings (inserted only if no training with the same name and date exists)
INSERT INTO training (trainee_id, trainer_id, training_name, training_type_id, training_date, training_duration)
SELECT te.id, tr.id, 'Full Body Strength', tt.id, DATE '2026-12-01', 60
FROM trainee te
JOIN users ue ON ue.id = te.user_id AND ue.username = 'Juanes.Valencia'
JOIN trainer tr ON TRUE
JOIN users ur ON ur.id = tr.user_id AND ur.username = 'Sebastian.Bejarano'
JOIN training_type tt ON tt.name = 'STRENGTH'
WHERE NOT EXISTS (
    SELECT 1 FROM training t WHERE t.training_name = 'Full Body Strength' AND t.training_date = DATE '2026-12-01'
);

INSERT INTO training (trainee_id, trainer_id, training_name, training_type_id, training_date, training_duration)
SELECT te.id, tr.id, 'HIIT Cardio Blast', tt.id, DATE '2026-12-03', 45
FROM trainee te
JOIN users ue ON ue.id = te.user_id AND ue.username = 'Antonio.Perez'
JOIN trainer tr ON TRUE
JOIN users ur ON ur.id = tr.user_id AND ur.username = 'Robinson.Gomez'
JOIN training_type tt ON tt.name = 'CARDIO'
WHERE NOT EXISTS (
    SELECT 1 FROM training t WHERE t.training_name = 'HIIT Cardio Blast' AND t.training_date = DATE '2026-12-03'
);

INSERT INTO training (trainee_id, trainer_id, training_name, training_type_id, training_date, training_duration)
SELECT te.id, tr.id, 'Morning Vinyasa', tt.id, DATE '2026-12-04', 50
FROM trainee te
JOIN users ue ON ue.id = te.user_id AND ue.username = 'Deiby.Lopez'
JOIN trainer tr ON TRUE
JOIN users ur ON ur.id = tr.user_id AND ur.username = 'Manuel.Rojas'
JOIN training_type tt ON tt.name = 'YOGA'
WHERE NOT EXISTS (
    SELECT 1 FROM training t WHERE t.training_name = 'Morning Vinyasa' AND t.training_date = DATE '2026-12-04'
);

COMMIT;
