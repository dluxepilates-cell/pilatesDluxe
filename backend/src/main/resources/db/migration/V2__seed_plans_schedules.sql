-- CHANGE: seed data lives in migrations (DB-driven), editable live from Admin Console - nothing hardcoded in code
INSERT INTO plans (name, description, session_count, validity_days, price_inr, badge, active) VALUES
    ('Introductory Reformer', 'Perfect first step - 4 group reformer sessions.', 4,  30, 6500.00,  'New Members',  TRUE),
    ('Signature Core Sculpt', 'Our most loved plan - 8 sessions in 30 days.',      8,  30, 12000.00, 'Most Popular', TRUE),
    ('Strength Builder',      '12 sessions across 45 days for steady progress.',   12, 45, 16500.00, NULL,           TRUE),
    ('D''Luxe Elite Unlimited', '30 sessions in 60 days with priority booking.',   30, 60, 32000.00, 'VIP Priority', TRUE);

INSERT INTO schedules (class_type, trainer_name, day_of_week, start_time, duration_minutes, capacity, active) VALUES
    ('Reformer Basics',    'Ananya Sharma',   1, '07:00', 60, 5, TRUE),
    ('Core Sculpt',        'Mehak Verma',     1, '18:30', 60, 5, TRUE),
    ('Reformer Flow',      'Riya Kapoor',     2, '08:00', 60, 5, TRUE),
    ('Power Pilates',      'Kavya Nair',      2, '19:00', 60, 5, TRUE),
    ('Reformer Basics',    'Ananya Sharma',   3, '07:00', 60, 5, TRUE),
    ('Stretch & Restore',  'Mehak Verma',     3, '17:30', 60, 5, TRUE),
    ('Core Sculpt',        'Riya Kapoor',     4, '07:00', 60, 5, TRUE),
    ('Reformer Flow',      'Kavya Nair',      4, '18:30', 60, 5, TRUE),
    ('Power Pilates',      'Ananya Sharma',   5, '08:00', 60, 5, TRUE),
    ('Stretch & Restore',  'Mehak Verma',     5, '19:00', 60, 5, TRUE),
    ('Reformer Basics',    'Riya Kapoor',     6, '09:00', 60, 5, TRUE),
    ('Core Sculpt',        'Kavya Nair',      6, '10:30', 60, 5, TRUE),
    ('Reformer Flow',      'Ananya Sharma',   7, '09:00', 60, 5, TRUE),
    ('Stretch & Restore',  'Mehak Verma',     7, '17:00', 60, 5, TRUE);
