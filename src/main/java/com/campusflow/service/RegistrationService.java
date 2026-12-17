package com.campusflow.service;

import com.campusflow.dao.RegistrationDAO;
import com.campusflow.exception.ResourceNotFoundException;
import com.campusflow.model.Event;
import com.campusflow.model.Registration;
import com.campusflow.model.Student;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Coordinates event registration, cancellation, capacity queries, participant listings,
 * and popularity calculation using {@link RegistrationDAO} for transactional persistence.
 */
public class RegistrationService {

    private final StudentService studentService;
    private final EventService eventService;
    private final RegistrationDAO registrationDAO;

    public RegistrationService(StudentService studentService, EventService eventService) {
        this(studentService, eventService, new RegistrationDAO());
    }

    public RegistrationService(StudentService studentService, EventService eventService, RegistrationDAO registrationDAO) {
        this.studentService = studentService;
        this.eventService = eventService;
        this.registrationDAO = registrationDAO;
    }

    /**
     * Atomically registers a student for an event within a database transaction.
     */
    public Registration registerForEvent(int studentId, int eventId) {
        validatePositiveIds(studentId, eventId);
        return registrationDAO.registerStudent(studentId, eventId);
    }

    /**
     * Cancels an active confirmed registration within a database transaction.
     */
    public Registration cancelRegistration(int studentId, int eventId) {
        validatePositiveIds(studentId, eventId);
        return registrationDAO.cancelRegistration(studentId, eventId);
    }

    /**
     * Returns the number of confirmed registrations for an event.
     */
    public int getConfirmedCount(int eventId) {
        eventService.getEventById(eventId);
        return registrationDAO.countConfirmedByEventId(eventId);
    }

    /**
     * Returns the number of available seats remaining for an event.
     */
    public int getRemainingCapacity(int eventId) {
        Event event = eventService.getEventById(eventId);
        int confirmed = registrationDAO.countConfirmedByEventId(eventId);
        return Math.max(0, event.getCapacity() - confirmed);
    }

    /**
     * Returns all registration records (confirmed and cancelled) for a student.
     */
    public List<Registration> getRegistrationsForStudent(int studentId) {
        studentService.getStudentById(studentId);
        return registrationDAO.findByStudentId(studentId);
    }

    /**
     * Returns all students with an active confirmed registration for the given event.
     */
    public List<Student> getRegisteredParticipants(int eventId) {
        eventService.getEventById(eventId);
        return registrationDAO.findConfirmedParticipantsByEventId(eventId);
    }

    /**
     * Returns a map of event ID to confirmed participant count across all events.
     */
    public Map<Integer, Integer> getConfirmedCountsByEvent() {
        Map<Integer, Integer> grouped = registrationDAO.countConfirmedGroupedByEvent();
        Map<Integer, Integer> counts = new HashMap<>();
        for (Event event : eventService.getAllEvents()) {
            counts.put(event.getId(), grouped.getOrDefault(event.getId(), 0));
        }
        return counts;
    }

    /**
     * Returns the event with the highest number of confirmed registrations, if at least one exists.
     */
    public Optional<Event> getMostPopularEvent() {
        return registrationDAO.findMostPopularEvent();
    }

    private static void validatePositiveIds(int studentId, int eventId) {
        if (studentId <= 0) {
            throw new ResourceNotFoundException("Student ID must be positive: " + studentId);
        }
        if (eventId <= 0) {
            throw new ResourceNotFoundException("Event ID must be positive: " + eventId);
        }
    }
}
