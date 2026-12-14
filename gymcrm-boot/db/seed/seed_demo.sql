-- Seeder idempotente de datos de prueba para Gym CRM (PostgreSQL)
-- Puede ejecutarse varias veces o desde distintos PCs: solo inserta una vez (ON CONFLICT DO NOTHING).
-- No se coloca en db/migration para no contaminar los tests en H2.

BEGIN;

-- 1. Usuarios de Trainers (3): Sebastian, Robinson y Manuel
INSERT INTO users (first_name, last_name, username, password, is_active) VALUES
    ('Sebastian', 'Castro', 'Sebastian.Castro', 'Trainer123', TRUE),
    ('Robinson',  'Gomez',  'Robinson.Gomez',   'Trainer123', TRUE),
    ('Manuel',    'Rojas',  'Manuel.Rojas',     'Trainer123', TRUE)
ON CONFLICT (username) DO NOTHING;

-- 2. Usuarios de Trainees (4): Juanes, Antonio, Deiby y Mateo
INSERT INTO users (first_name, last_name, username, password, is_active) VALUES
    ('Juanes',  'Valencia', 'Juanes.Valencia', 'Trainee123', TRUE),
    ('Antonio', 'Perez',    'Antonio.Perez',   'Trainee123', TRUE),
    ('Deiby',   'Lopez',    'Deiby.Lopez',     'Trainee123', TRUE),
    ('Mateo',   'Ramirez',  'Mateo.Ramirez',   'Trainee123', TRUE)
ON CONFLICT (username) DO NOTHING;

-- 3. Trainers (vinculados a users y training_type)
INSERT INTO trainer (specialization_id, user_id)
SELECT tt.id, u.id
FROM users u
JOIN training_type tt ON tt.name = 'STRENGTH'
WHERE u.username = 'Sebastian.Castro'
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

-- 4. Trainees (vinculados a users)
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

-- 5. Relación muchos a muchos trainee_trainer
INSERT INTO trainee_trainer (trainee_id, trainer_id)
SELECT te.id, tr.id
FROM trainee te
JOIN users ue ON ue.id = te.user_id
JOIN trainer tr ON TRUE
JOIN users ur ON ur.id = tr.user_id
WHERE (ue.username = 'Juanes.Valencia' AND ur.username IN ('Sebastian.Castro', 'Robinson.Gomez'))
   OR (ue.username = 'Antonio.Perez'   AND ur.username = 'Sebastian.Castro')
   OR (ue.username = 'Deiby.Lopez'     AND ur.username = 'Manuel.Rojas')
   OR (ue.username = 'Mateo.Ramirez'   AND ur.username = 'Robinson.Gomez')
ON CONFLICT DO NOTHING;

-- 6. Trainings de ejemplo (solo inserta si no existe uno con el mismo nombre y fecha)
INSERT INTO training (trainee_id, trainer_id, training_name, training_type_id, training_date, training_duration)
SELECT te.id, tr.id, 'Full Body Strength', tt.id, DATE '2026-12-01', 60
FROM trainee te
JOIN users ue ON ue.id = te.user_id AND ue.username = 'Juanes.Valencia'
JOIN trainer tr ON TRUE
JOIN users ur ON ur.id = tr.user_id AND ur.username = 'Sebastian.Castro'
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
