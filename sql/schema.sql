CREATE DATABASE IF NOT EXISTS leavescheduler;
USE leavescheduler;

CREATE TABLE IF NOT EXISTS users (
    user_id VARCHAR(20) NOT NULL,
    name VARCHAR(100) NOT NULL,
    email VARCHAR(120) PRIMARY KEY,
    password VARCHAR(100) NOT NULL,
    department VARCHAR(80) NOT NULL,
    role VARCHAR(40) NOT NULL,
    superior_email VARCHAR(120) NOT NULL DEFAULT '',
    join_date DATE NOT NULL
);

CREATE TABLE IF NOT EXISTS leave_balances (
    email VARCHAR(120) NOT NULL,
    leave_type VARCHAR(20) NOT NULL,
    balance_days INT NOT NULL,
    PRIMARY KEY (email, leave_type),
    FOREIGN KEY (email) REFERENCES users(email) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS leave_applications (
    application_id VARCHAR(20) PRIMARY KEY,
    applicant_email VARCHAR(120) NOT NULL,
    superior_email VARCHAR(120) NOT NULL,
    leave_type VARCHAR(20) NOT NULL,
    from_date DATE NOT NULL,
    to_date DATE NOT NULL,
    working_days INT NOT NULL,
    reason VARCHAR(255) NOT NULL,
    contact_address VARCHAR(255) NOT NULL,
    status VARCHAR(30) NOT NULL,
    submitted_at DATETIME NOT NULL,
    updated_at DATETIME NOT NULL,
    approver_comment VARCHAR(255) NOT NULL DEFAULT '',
    FOREIGN KEY (applicant_email) REFERENCES users(email) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS holidays (
    holiday_date DATE PRIMARY KEY,
    name VARCHAR(120) NOT NULL,
    category VARCHAR(40) NOT NULL
);

CREATE TABLE IF NOT EXISTS notifications (
    id VARCHAR(20) PRIMARY KEY,
    recipient_email VARCHAR(120) NOT NULL,
    subject VARCHAR(200) NOT NULL,
    body TEXT NOT NULL,
    created_at DATETIME NOT NULL,
    is_read BOOLEAN NOT NULL DEFAULT FALSE
);

-- ==================== INITIAL DATA ====================

INSERT IGNORE INTO users (user_id, name, email, password, department, role, superior_email, join_date) VALUES
('EMP01', 'Arjun Mehta', 'md@org.com', 'pass123', 'Executive', 'MANAGING_DIRECTOR', '', '2020-04-01'),
('EMP02', 'Priya Nair', 'bm@org.com', 'pass123', 'Engineering', 'BUSINESS_MANAGER', 'md@org.com', '2021-06-15'),
('EMP03', 'Rohan Kulkarni', 'manager@org.com', 'pass123', 'Engineering', 'MANAGER', 'bm@org.com', '2022-02-10'),
('EMP04', 'Ananya Sharma', 'engineer@org.com', 'pass123', 'Engineering', 'ENGINEER', 'manager@org.com', '2024-07-01'),
('FAC01', 'Dr. Kavita Rao', 'principal@college.edu', 'pass123', 'Administration', 'PRINCIPAL', '', '2019-08-01'),
('FAC02', 'Dr. Suresh Iyer', 'hod@college.edu', 'pass123', 'Computer Applications', 'HOD', 'principal@college.edu', '2021-01-05'),
('FAC03', 'Prof. Neha Verma', 'professor@college.edu', 'pass123', 'Computer Applications', 'PROFESSOR', 'hod@college.edu', '2022-09-12'),
('FAC04', 'Vikram Das', 'lecturer@college.edu', 'pass123', 'Computer Applications', 'LECTURER', 'hod@college.edu', '2025-01-20');

INSERT IGNORE INTO leave_balances (email, leave_type, balance_days) VALUES
('md@org.com', 'CASUAL', 6), ('md@org.com', 'SICK', 4), ('md@org.com', 'EARNED', 5),
('bm@org.com', 'CASUAL', 6), ('bm@org.com', 'SICK', 4), ('bm@org.com', 'EARNED', 5),
('manager@org.com', 'CASUAL', 6), ('manager@org.com', 'SICK', 4), ('manager@org.com', 'EARNED', 5),
('engineer@org.com', 'CASUAL', 6), ('engineer@org.com', 'SICK', 4), ('engineer@org.com', 'EARNED', 5),
('principal@college.edu', 'CASUAL', 6), ('principal@college.edu', 'SICK', 4), ('principal@college.edu', 'EARNED', 5),
('hod@college.edu', 'CASUAL', 6), ('hod@college.edu', 'SICK', 4), ('hod@college.edu', 'EARNED', 5),
('professor@college.edu', 'CASUAL', 6), ('professor@college.edu', 'SICK', 4), ('professor@college.edu', 'EARNED', 5),
('lecturer@college.edu', 'CASUAL', 6), ('lecturer@college.edu', 'SICK', 4), ('lecturer@college.edu', 'EARNED', 5);

INSERT IGNORE INTO holidays (holiday_date, name, category) VALUES
('2026-01-01', 'New Year''s Day', 'General'),
('2026-01-26', 'Republic Day', 'National'),
('2026-05-01', 'May Day / Labour Day', 'National'),
('2026-08-15', 'Independence Day', 'National'),
('2026-10-02', 'Gandhi Jayanti', 'National'),
('2026-11-01', 'Karnataka Rajyotsava', 'Regional'),
('2026-12-25', 'Christmas Day', 'General');

INSERT IGNORE INTO leave_applications
(application_id, applicant_email, superior_email, leave_type, from_date, to_date, working_days, reason, contact_address, status, submitted_at, updated_at, approver_comment)
VALUES
('LV-0901', 'engineer@org.com', 'manager@org.com', 'CASUAL', '2025-03-10', '2025-03-11', 2, 'Family function', 'Bengaluru, +91-9876543210', 'APPROVED', '2025-03-05 10:00:00', '2025-03-06 09:30:00', 'Approved - enjoy!'),
('LV-0999', 'engineer@org.com', 'manager@org.com', 'SICK', '2026-12-14', '2026-12-14', 1, 'Dental appointment', 'Indiranagar, Bengaluru', 'PENDING', DATE_SUB(NOW(), INTERVAL 72 HOUR), DATE_SUB(NOW(), INTERVAL 72 HOUR), '');
