package com.campusflow.model;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class ModelTest {

    @Test
    void studentModelStoresFieldsAndHidesPasswordInToString() {
        LocalDateTime now = LocalDateTime.of(2026, 12, 17, 9, 0);
        Student student = new Student(1, "Aarav Patel", "aarav@campus.edu", "secret-hash", "Computer Science", now);

        assertEquals(1, student.getId());
        assertEquals("Aarav Patel", student.getName());
        assertEquals("aarav@campus.edu", student.getEmail());
        assertEquals("secret-hash", student.getPasswordHash());
        assertEquals("Computer Science", student.getDepartment());
        assertEquals(now, student.getCreatedAt());
        assertFalse(student.toString().contains("secret-hash"));
    }

    @Test
    void adminModelStoresFieldsAndHidesPasswordInToString() {
        LocalDateTime now = LocalDateTime.of(2026, 12, 17, 9, 0);
        Admin admin = new Admin(1, "admin", "System Admin", "admin@campus.edu", "admin-hash", now);

        assertEquals(1, admin.getId());
        assertEquals("admin", admin.getUsername());
        assertEquals("System Admin", admin.getName());
        assertEquals("admin@campus.edu", admin.getEmail());
        assertEquals("admin-hash", admin.getPasswordHash());
        assertEquals(now, admin.getCreatedAt());
        assertFalse(admin.toString().contains("admin-hash"));
    }

    @Test
    void eventModelStoresScheduleAndCapacity() {
        LocalDateTime eventDate = LocalDateTime.of(2027, 1, 15, 14, 30);
        Event event = new Event("Java Hackathon", "24-hour coding event", "Main Auditorium", eventDate, 120, 1);
        event.setId(10);

        assertEquals(10, event.getId());
        assertEquals("Java Hackathon", event.getTitle());
        assertEquals("24-hour coding event", event.getDescription());
        assertEquals("Main Auditorium", event.getVenue());
        assertEquals(eventDate, event.getEventDate());
        assertEquals(120, event.getCapacity());
        assertEquals(1, event.getCreatedByAdminId());
    }

    @Test
    void registrationModelTracksStatus() {
        LocalDateTime registeredAt = LocalDateTime.of(2026, 12, 17, 10, 15);
        Registration registration = new Registration(5, 1, 10, Registration.Status.CONFIRMED, registeredAt);

        assertEquals(5, registration.getId());
        assertEquals(1, registration.getStudentId());
        assertEquals(10, registration.getEventId());
        assertEquals(Registration.Status.CONFIRMED, registration.getStatus());
        assertEquals(registeredAt, registration.getRegisteredAt());

        registration.setStatus(Registration.Status.CANCELLED);
        assertEquals(Registration.Status.CANCELLED, registration.getStatus());
    }
}
