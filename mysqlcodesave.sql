CREATE DATABASE parking_system;
USE parking_system;

CREATE TABLE users (
    id INT PRIMARY KEY AUTO_INCREMENT,
    username VARCHAR(50) UNIQUE NOT NULL,
    password VARCHAR(100) NOT NULL,
    full_name VARCHAR(100),
    email VARCHAR(100),
    role ENUM('ADMIN', 'STAFF') DEFAULT 'STAFF',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    last_login TIMESTAMP NULL,
    is_active BOOLEAN DEFAULT true
);

-- Insert default users
INSERT INTO users (username, password, full_name, email, role) VALUES 
('admin', 'admin123', 'Administrator', 'admin@parking.com', 'ADMIN'),
('staff', 'staff123', 'John Staff', 'staff@parking.com', 'STAFF');

-- ===========================================
-- 2. CREATE PARKING SLOTS TABLE
-- ===========================================
CREATE TABLE parking_slots (
    id INT PRIMARY KEY AUTO_INCREMENT,
    slot_number VARCHAR(10) UNIQUE NOT NULL,
    floor VARCHAR(10) DEFAULT 'B1',
    spot_type ENUM('REGULAR', 'VIP', 'HANDICAP', 'ELECTRIC') DEFAULT 'REGULAR',
    status ENUM('AVAILABLE', 'OCCUPIED', 'RESERVED') DEFAULT 'AVAILABLE',
    hourly_rate DECIMAL(10,2) DEFAULT 10.00
);

-- Insert parking slots A5 to A100 (96 slots)
DELIMITER $$
CREATE PROCEDURE create_parking_slots()
BEGIN
    DECLARE i INT DEFAULT 5;
    WHILE i <= 100 DO
        INSERT INTO parking_slots (slot_number, status) 
        VALUES (CONCAT('A', i), 'AVAILABLE');
        SET i = i + 1;
    END WHILE;
END$$
DELIMITER ;

CALL create_parking_slots();
DROP PROCEDURE create_parking_slots;

-- Assign floors (20 slots per floor)
UPDATE parking_slots SET floor = 'B1' WHERE slot_number <= 'A24';
UPDATE parking_slots SET floor = 'B2' WHERE slot_number > 'A24' AND slot_number <= 'A44';
UPDATE parking_slots SET floor = 'B3' WHERE slot_number > 'A44' AND slot_number <= 'A64';
UPDATE parking_slots SET floor = 'B4' WHERE slot_number > 'A64' AND slot_number <= 'A84';
UPDATE parking_slots SET floor = 'B5' WHERE slot_number > 'A84';

-- ===========================================
-- 3. CREATE PARKING RECORDS TABLE
-- ===========================================
CREATE TABLE parking_records (
    id INT PRIMARY KEY AUTO_INCREMENT,
    vehicle_number VARCHAR(20) NOT NULL,
    vehicle_type ENUM('BIKE', 'CAR', 'SUV', 'TRUCK', 'BUS', 'ELECTRIC', 'MINI_TRUCK') NOT NULL,
    entry_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    exit_time TIMESTAMP NULL,
    slot_id INT,
    amount DECIMAL(10,2) DEFAULT 0,
    payment_status ENUM('PAID', 'UNPAID') DEFAULT 'UNPAID',
    payment_method VARCHAR(50),
    staff_id INT,
    owner_name VARCHAR(100),
    owner_phone VARCHAR(20),
    notes TEXT,
    FOREIGN KEY (slot_id) REFERENCES parking_slots(id),
    FOREIGN KEY (staff_id) REFERENCES users(id),
    INDEX idx_vehicle (vehicle_number),
    INDEX idx_entry (entry_time)
);

-- ===========================================
-- 4. CREATE PAYMENTS TABLE
-- ===========================================
CREATE TABLE payments (
    id INT PRIMARY KEY AUTO_INCREMENT,
    record_id INT UNIQUE,
    amount DECIMAL(10,2) NOT NULL,
    payment_method VARCHAR(50) DEFAULT 'CASH',
    payment_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (record_id) REFERENCES parking_records(id)
);

-- ===========================================
-- 5. CREATE BOOKINGS TABLE
-- ===========================================
CREATE TABLE bookings (
    id INT PRIMARY KEY AUTO_INCREMENT,
    customer_name VARCHAR(100) NOT NULL,
    customer_phone VARCHAR(20),
    customer_email VARCHAR(100),
    vehicle_number VARCHAR(20) NOT NULL,
    vehicle_type VARCHAR(20),
    spot_type VARCHAR(20),
    spot_number VARCHAR(10),
    start_datetime DATETIME NOT NULL,
    end_datetime DATETIME NOT NULL,
    recurring BOOLEAN DEFAULT FALSE,
    recurring_type VARCHAR(20),
    status VARCHAR(20) DEFAULT 'Active',
    amount DECIMAL(10,2),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    created_by INT,
    notes TEXT,
    FOREIGN KEY (created_by) REFERENCES users(id)
);

-- ===========================================
-- 6. CREATE PROBLEMS TABLE
-- ===========================================
CREATE TABLE problems (
    id INT PRIMARY KEY AUTO_INCREMENT,
    problem_type VARCHAR(50) NOT NULL,
    priority ENUM('Low', 'Medium', 'High', 'Critical') DEFAULT 'Medium',
    status ENUM('Open', 'In Progress', 'Resolved', 'Closed') DEFAULT 'Open',
    reporter_name VARCHAR(100) NOT NULL,
    reporter_phone VARCHAR(20),
    reporter_email VARCHAR(100),
    location VARCHAR(100),
    description TEXT,
    assigned_to INT,
    resolved_by INT,
    resolution_notes TEXT,
    resolved_at TIMESTAMP NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    created_by INT,
    FOREIGN KEY (assigned_to) REFERENCES users(id),
    FOREIGN KEY (resolved_by) REFERENCES users(id),
    FOREIGN KEY (created_by) REFERENCES users(id)
);

-- ===========================================
-- 7. CREATE ACTIVITY LOGS TABLE
-- ===========================================
CREATE TABLE activity_logs (
    id INT PRIMARY KEY AUTO_INCREMENT,
    user_id INT,
    action VARCHAR(50),
    details TEXT,
    ip_address VARCHAR(45),
    timestamp TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (user_id) REFERENCES users(id),
    INDEX idx_timestamp (timestamp)
);

-- ===========================================
-- 8. CREATE SETTINGS TABLE
-- ===========================================
CREATE TABLE settings (
    id INT PRIMARY KEY DEFAULT 1,
    bike_rate DECIMAL(10,2) DEFAULT 5.00,
    car_rate DECIMAL(10,2) DEFAULT 10.00,
    suv_rate DECIMAL(10,2) DEFAULT 15.00,
    truck_rate DECIMAL(10,2) DEFAULT 20.00,
    bus_rate DECIMAL(10,2) DEFAULT 25.00,
    electric_rate DECIMAL(10,2) DEFAULT 8.00,
    mini_truck_rate DECIMAL(10,2) DEFAULT 18.00,
    grace_period INT DEFAULT 15,
    max_daily DECIMAL(10,2) DEFAULT 100.00,
    weekend_rate_enabled BOOLEAN DEFAULT FALSE,
    weekend_multiplier DECIMAL(3,2) DEFAULT 1.50,
    auto_backup BOOLEAN DEFAULT FALSE,
    backup_frequency VARCHAR(20) DEFAULT 'Daily',
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
);

-- Insert default settings
INSERT INTO settings (id) VALUES (1);

-- ===========================================
-- 9. INSERT SAMPLE DATA FOR TESTING
-- ===========================================

-- Add some sample parking records (for testing exit feature)
INSERT INTO parking_records (vehicle_number, vehicle_type, entry_time, slot_id, staff_id, owner_name, owner_phone) VALUES
('MH20AB1234', 'CAR', DATE_SUB(NOW(), INTERVAL 2 HOUR), 1, 1, 'Rahul Sharma', '9876543210'),
('MH20GT650', 'BIKE', DATE_SUB(NOW(), INTERVAL 3 HOUR), 2, 2, 'Amit Patel', '9876543211'),
('MH20TRK789', 'TRUCK', DATE_SUB(NOW(), INTERVAL 5 HOUR), 3, 1, 'Vijay Singh', '9876543212'),
('MH20BUS001', 'BUS', DATE_SUB(NOW(), INTERVAL 1 HOUR), 4, 2, 'Suresh Kumar', '9876543213'),
('MH20ELEC01', 'ELECTRIC', DATE_SUB(NOW(), INTERVAL 4 HOUR), 5, 1, 'Priya Desai', '9876543214');

-- Update corresponding slots to OCCUPIED
UPDATE parking_slots SET status = 'OCCUPIED' WHERE id IN (1,2,3,4,5);

-- ===========================================
-- 10. VERIFY ALL TABLES
-- ===========================================
SELECT 'USERS' as table_name, COUNT(*) as record_count FROM users
UNION ALL
SELECT 'PARKING_SLOTS', COUNT(*) FROM parking_slots
UNION ALL
SELECT 'PARKING_RECORDS', COUNT(*) FROM parking_records
UNION ALL
SELECT 'PAYMENTS', COUNT(*) FROM payments
UNION ALL
SELECT 'BOOKINGS', COUNT(*) FROM bookings
UNION ALL
SELECT 'PROBLEMS', COUNT(*) FROM problems
UNION ALL
SELECT 'ACTIVITY_LOGS', COUNT(*) FROM activity_logs
UNION ALL
SELECT 'SETTINGS', COUNT(*) FROM settings;

-- ===========================================
-- 11. SHOW SAMPLE DATA
-- ===========================================
SELECT '=== USERS ===' as '';
SELECT id, username, full_name, role, is_active FROM users;

SELECT '=== PARKING SLOTS (First 10) ===' as '';
SELECT id, slot_number, floor, status FROM parking_slots LIMIT 10;

SELECT '=== PARKING RECORDS (Active) ===' as '';
SELECT id, vehicle_number, vehicle_type, entry_time, slot_id 
FROM parking_records WHERE exit_time IS NULL;

SELECT '=== DATABASE CREATION COMPLETE ===' as '';
SELECT CONCAT('Total Slots: ', COUNT(*)) as info FROM parking_slots;