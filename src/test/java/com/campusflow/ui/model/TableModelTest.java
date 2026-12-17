package com.campusflow.ui.model;

import com.campusflow.model.Event;
import com.campusflow.model.Registration;
import com.campusflow.model.Student;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TableModelTest {

    @Test
    void eventTableModelHandlesEmptyNullAndValidData() {
        EventTableModel model = new EventTableModel();
        assertEquals(0, model.getRowCount());
        assertEquals(7, model.getColumnCount());
        assertEquals("ID", model.getColumnName(0));
        assertEquals("Title", model.getColumnName(1));
        assertEquals("Venue", model.getColumnName(2));
        assertEquals("Date & Time", model.getColumnName(3));
        assertEquals("Capacity", model.getColumnName(4));
        assertEquals("Registered", model.getColumnName(5));
        assertEquals("Available", model.getColumnName(6));
        assertNull(model.getEventAt(0));
        assertNull(model.getValueAt(0, 0));

        model.setData(null, null);
        assertEquals(0, model.getRowCount());

        LocalDateTime eventDate = LocalDateTime.of(2027, 2, 10, 14, 30);
        Event hackathon = new Event(1, "Hackathon", "24h code", "Auditorium", eventDate, 50, 1, null);
        Event overbooked = new Event(2, null, null, null, null, 5, 1, null);

        AtomicBoolean notified = new AtomicBoolean(false);
        model.addTableModelListener(e -> notified.set(true));

        model.setData(Arrays.asList(hackathon, null, overbooked), Map.of(1, 18, 2, 8));

        assertTrue(notified.get());
        assertEquals(2, model.getRowCount());
        assertSame(hackathon, model.getEventAt(0));

        assertEquals(1, model.getValueAt(0, 0));
        assertEquals("Hackathon", model.getValueAt(0, 1));
        assertEquals("Auditorium", model.getValueAt(0, 2));
        assertEquals("2027-02-10 14:30", model.getValueAt(0, 3));
        assertEquals(50, model.getValueAt(0, 4));
        assertEquals(18, model.getValueAt(0, 5));
        assertEquals(32, model.getValueAt(0, 6));

        // Null fields and clamped availability when registered >= capacity
        assertEquals(2, model.getValueAt(1, 0));
        assertEquals("", model.getValueAt(1, 1));
        assertEquals("", model.getValueAt(1, 2));
        assertEquals("", model.getValueAt(1, 3));
        assertEquals(5, model.getValueAt(1, 4));
        assertEquals(8, model.getValueAt(1, 5));
        assertEquals(0, model.getValueAt(1, 6));
    }

    @Test
    void registrationTableModelDisplaysStatusDatesAndFallbackEventInfo() {
        RegistrationTableModel model = new RegistrationTableModel();
        assertEquals(0, model.getRowCount());
        assertEquals(7, model.getColumnCount());
        assertEquals("Reg ID", model.getColumnName(0));
        assertEquals("Event ID", model.getColumnName(1));
        assertEquals("Event Title", model.getColumnName(2));
        assertEquals("Venue", model.getColumnName(3));
        assertEquals("Event Date", model.getColumnName(4));
        assertEquals("Status", model.getColumnName(5));
        assertEquals("Registered At", model.getColumnName(6));

        LocalDateTime eventDate = LocalDateTime.of(2027, 3, 20, 9, 15);
        LocalDateTime registeredAt = LocalDateTime.of(2026, 12, 17, 11, 5);
        Event event = new Event(10, "AI Summit", "Talks", "Hall A", eventDate, 100, 1, null);

        Registration confirmed = new Registration(101, 5, 10, Registration.Status.CONFIRMED, registeredAt);
        Registration cancelledUnknownEvent = new Registration(102, 5, 99, Registration.Status.CANCELLED, null);

        model.setData(Arrays.asList(confirmed, null, cancelledUnknownEvent), Map.of(10, event));

        assertEquals(2, model.getRowCount());
        assertSame(confirmed, model.getRegistrationAt(0));

        assertEquals(101, model.getValueAt(0, 0));
        assertEquals(10, model.getValueAt(0, 1));
        assertEquals("AI Summit", model.getValueAt(0, 2));
        assertEquals("Hall A", model.getValueAt(0, 3));
        assertEquals("2027-03-20 09:15", model.getValueAt(0, 4));
        assertEquals("CONFIRMED", model.getValueAt(0, 5));
        assertEquals("2026-12-17 11:05", model.getValueAt(0, 6));

        assertEquals(102, model.getValueAt(1, 0));
        assertEquals(99, model.getValueAt(1, 1));
        assertEquals("Event #99", model.getValueAt(1, 2));
        assertEquals("", model.getValueAt(1, 3));
        assertEquals("", model.getValueAt(1, 4));
        assertEquals("CANCELLED", model.getValueAt(1, 5));
        assertEquals("", model.getValueAt(1, 6));

        model.setData(null, null);
        assertEquals(0, model.getRowCount());
        assertNull(model.getRegistrationAt(0));
    }

    @Test
    void participantTableModelHandlesEmptyNullAndValidStudents() {
        ParticipantTableModel model = new ParticipantTableModel();
        assertEquals(0, model.getRowCount());
        assertEquals(5, model.getColumnCount());
        assertEquals("Student ID", model.getColumnName(0));
        assertEquals("Name", model.getColumnName(1));
        assertEquals("Email", model.getColumnName(2));
        assertEquals("Department", model.getColumnName(3));
        assertEquals("Registered On", model.getColumnName(4));

        LocalDateTime createdAt = LocalDateTime.of(2026, 12, 17, 12, 0);
        Student s1 = new Student(7, "Meera Nair", "meera@campus.edu", "hash", "CS", createdAt);
        Student s2 = new Student(8, null, null, "hash", null, null);

        model.setData(Arrays.asList(s1, null, s2));

        assertEquals(2, model.getRowCount());
        assertSame(s1, model.getParticipantAt(0));

        assertEquals(7, model.getValueAt(0, 0));
        assertEquals("Meera Nair", model.getValueAt(0, 1));
        assertEquals("meera@campus.edu", model.getValueAt(0, 2));
        assertEquals("CS", model.getValueAt(0, 3));
        assertEquals("2026-12-17 12:00", model.getValueAt(0, 4));

        assertEquals(8, model.getValueAt(1, 0));
        assertEquals("", model.getValueAt(1, 1));
        assertEquals("", model.getValueAt(1, 2));
        assertEquals("", model.getValueAt(1, 3));
        assertEquals("", model.getValueAt(1, 4));

        model.setData(List.of());
        assertEquals(0, model.getRowCount());
        assertNull(model.getParticipantAt(-1));
    }
}
