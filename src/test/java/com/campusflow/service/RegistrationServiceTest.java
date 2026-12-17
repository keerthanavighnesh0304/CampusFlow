package com.campusflow.service;

import com.campusflow.exception.DuplicateRegistrationException;
import com.campusflow.exception.EventFullException;
import com.campusflow.exception.ResourceNotFoundException;
import com.campusflow.model.Event;
import com.campusflow.model.Registration;
import com.campusflow.model.Student;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RegistrationServiceTest {

    private StudentService studentService;
    private EventService eventService;
    private RegistrationService registrationService;
    private Student alice;
    private Student bob;
    private Student charlie;
    private Event limitedEvent;
    private Event popularEvent;

    @BeforeEach
    void setUp() {
        InMemoryTestDaos.InMemoryStudentDAO studentDAO = new InMemoryTestDaos.InMemoryStudentDAO();
        InMemoryTestDaos.InMemoryAdminDAO adminDAO = new InMemoryTestDaos.InMemoryAdminDAO();
        InMemoryTestDaos.InMemoryEventDAO eventDAO = new InMemoryTestDaos.InMemoryEventDAO();
        InMemoryTestDaos.InMemoryRegistrationDAO registrationDAO =
                new InMemoryTestDaos.InMemoryRegistrationDAO(studentDAO, eventDAO);

        studentService = new StudentService(studentDAO);
        AdminService adminService = new AdminService(adminDAO);
        adminService.ensureDefaultAdminExists();
        eventService = new EventService(eventDAO, adminService);
        registrationService = new RegistrationService(studentService, eventService, registrationDAO);

        alice = studentService.registerStudent("Alice", "alice@campus.edu", "pass123", "CS");
        bob = studentService.registerStudent("Bob", "bob@campus.edu", "pass123", "ECE");
        charlie = studentService.registerStudent("Charlie", "charlie@campus.edu", "pass123", "ME");

        LocalDateTime future = LocalDateTime.now().plusDays(7).withNano(0);
        limitedEvent = eventService.createEvent("Robotics Lab", "Hands-on session", "Lab A", future, 2, 1);
        popularEvent = eventService.createEvent("Tech Fest", "Annual expo", "Quad", future.plusDays(1), 100, 1);
    }

    @Test
    void registersAndCancelsSuccessfully() {
        Registration registration = registrationService.registerForEvent(alice.getId(), limitedEvent.getId());

        assertEquals(Registration.Status.CONFIRMED, registration.getStatus());
        assertEquals(1, registrationService.getConfirmedCount(limitedEvent.getId()));
        assertEquals(1, registrationService.getRemainingCapacity(limitedEvent.getId()));

        List<Student> participants = registrationService.getRegisteredParticipants(limitedEvent.getId());
        assertEquals(1, participants.size());
        assertEquals(alice.getId(), participants.get(0).getId());

        Registration cancelled = registrationService.cancelRegistration(alice.getId(), limitedEvent.getId());
        assertEquals(Registration.Status.CANCELLED, cancelled.getStatus());
        assertEquals(0, registrationService.getConfirmedCount(limitedEvent.getId()));
        assertEquals(2, registrationService.getRemainingCapacity(limitedEvent.getId()));
    }

    @Test
    void preventsDuplicateRegistration() {
        registrationService.registerForEvent(alice.getId(), limitedEvent.getId());

        assertThrows(DuplicateRegistrationException.class, () ->
                registrationService.registerForEvent(alice.getId(), limitedEvent.getId()));
    }

    @Test
    void throwsOnInvalidStudentOrEventId() {
        assertThrows(ResourceNotFoundException.class, () ->
                registrationService.registerForEvent(999, limitedEvent.getId()));
        assertThrows(ResourceNotFoundException.class, () ->
                registrationService.registerForEvent(alice.getId(), 999));
        assertThrows(ResourceNotFoundException.class, () ->
                registrationService.cancelRegistration(999, limitedEvent.getId()));
    }

    @Test
    void enforcesEventCapacityAndFreesSeatOnCancellation() {
        registrationService.registerForEvent(alice.getId(), limitedEvent.getId());
        registrationService.registerForEvent(bob.getId(), limitedEvent.getId());

        assertThrows(EventFullException.class, () ->
                registrationService.registerForEvent(charlie.getId(), limitedEvent.getId()));

        registrationService.cancelRegistration(bob.getId(), limitedEvent.getId());
        Registration charlieReg = registrationService.registerForEvent(charlie.getId(), limitedEvent.getId());
        assertEquals(Registration.Status.CONFIRMED, charlieReg.getStatus());
        assertEquals(2, registrationService.getConfirmedCount(limitedEvent.getId()));
    }

    @Test
    void allowsReRegistrationAfterCancellation() {
        Registration first = registrationService.registerForEvent(alice.getId(), limitedEvent.getId());
        registrationService.cancelRegistration(alice.getId(), limitedEvent.getId());

        Registration reRegistered = registrationService.registerForEvent(alice.getId(), limitedEvent.getId());
        assertEquals(first.getId(), reRegistered.getId());
        assertEquals(Registration.Status.CONFIRMED, reRegistered.getStatus());
        assertEquals(1, registrationService.getConfirmedCount(limitedEvent.getId()));
    }

    @Test
    void identifiesMostPopularEvent() {
        assertTrue(registrationService.getMostPopularEvent().isEmpty());

        registrationService.registerForEvent(alice.getId(), limitedEvent.getId());
        registrationService.registerForEvent(alice.getId(), popularEvent.getId());
        registrationService.registerForEvent(bob.getId(), popularEvent.getId());

        Optional<Event> mostPopular = registrationService.getMostPopularEvent();
        assertTrue(mostPopular.isPresent());
        assertEquals(popularEvent.getId(), mostPopular.get().getId());
    }
}
