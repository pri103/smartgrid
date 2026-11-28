-- Insert demo users if not present
INSERT INTO users (username, email, password, role)
VALUES 
  ('priya', 'priya@gridpulse.com', '$2a$10$u4xHXGHjafktrJPLRvgyzuPp0o/vRxmOk.T/w.JVKEZS1/oeWNvP6', 'USER'),
  ('rahul', 'rahul@gridpulse.com', '$2a$10$u4xHXGHjafktrJPLRvgyzuPp0o/vRxmOk.T/w.JVKEZS1/oeWNvP6', 'USER'),
  ('apex', 'contact@apexmanufacturing.com', '$2a$10$u4xHXGHjafktrJPLRvgyzuPp0o/vRxmOk.T/w.JVKEZS1/oeWNvP6', 'USER')
ON CONFLICT (username) DO NOTHING;

-- Insert M005 if not present
INSERT INTO meters (meter_number, location, owner, status, threshold)
VALUES ('M005', 'Apex Plant 2 - High Voltage Bay', 'Apex Manufacturing', 'ACTIVE', 75.0)
ON CONFLICT (meter_number) DO NOTHING;

-- Map meter ownership:
-- Priya owns M001 and M002
UPDATE meters SET user_id = (SELECT id FROM users WHERE username = 'priya'), owner = 'Priya' 
WHERE meter_number IN ('M001', 'M002');

-- Rahul owns M003 and M004
UPDATE meters SET user_id = (SELECT id FROM users WHERE username = 'rahul'), owner = 'Rahul' 
WHERE meter_number IN ('M003', 'M004');

-- Apex Manufacturing owns M005
UPDATE meters SET user_id = (SELECT id FROM users WHERE username = 'apex'), owner = 'Apex Manufacturing' 
WHERE meter_number IN ('M005', 'M500');

-- student_user owns M100, M01, M111
UPDATE meters SET user_id = (SELECT id FROM users WHERE username = 'student_user'), owner = 'student_user' 
WHERE meter_number IN ('M100', 'M01', 'M111');

