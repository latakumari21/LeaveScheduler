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
