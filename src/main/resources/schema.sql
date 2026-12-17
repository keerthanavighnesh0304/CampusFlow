-- CampusFlow MySQL 8.0 Schema
-- Run against the `campusflow` (or `campusflow_test`) database.

CREATE DATABASE IF NOT EXISTS campusflow
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE campusflow;

CREATE TABLE IF NOT EXISTS admins (
    id INT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(50) NOT NULL,
    name VARCHAR(100) NOT NULL,
    email VARCHAR(150) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_admins_username UNIQUE (username),
    CONSTRAINT uq_admins_email UNIQUE (email)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS students (
    id INT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    email VARCHAR(150) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    department VARCHAR(100) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_students_email UNIQUE (email),
    INDEX idx_students_department (department)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS events (
    id INT AUTO_INCREMENT PRIMARY KEY,
    title VARCHAR(150) NOT NULL,
    description TEXT,
    venue VARCHAR(150) NOT NULL,
    event_date DATETIME NOT NULL,
    capacity INT NOT NULL,
    created_by_admin_id INT NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_events_capacity CHECK (capacity > 0),
    CONSTRAINT fk_events_admin FOREIGN KEY (created_by_admin_id)
        REFERENCES admins (id)
        ON DELETE RESTRICT
        ON UPDATE CASCADE,
    INDEX idx_events_event_date (event_date),
    INDEX idx_events_title (title)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS registrations (
    id INT AUTO_INCREMENT PRIMARY KEY,
    student_id INT NOT NULL,
    event_id INT NOT NULL,
    status ENUM('CONFIRMED', 'CANCELLED') NOT NULL DEFAULT 'CONFIRMED',
    registered_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_registrations_student_event UNIQUE (student_id, event_id),
    CONSTRAINT fk_registrations_student FOREIGN KEY (student_id)
        REFERENCES students (id)
        ON DELETE CASCADE
        ON UPDATE CASCADE,
    CONSTRAINT fk_registrations_event FOREIGN KEY (event_id)
        REFERENCES events (id)
        ON DELETE CASCADE
        ON UPDATE CASCADE,
    INDEX idx_registrations_event_status (event_id, status),
    INDEX idx_registrations_student_status (student_id, status)
) ENGINE=InnoDB;
