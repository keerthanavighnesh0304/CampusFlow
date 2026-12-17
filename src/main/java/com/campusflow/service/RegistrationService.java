package com.campusflow.service;

import com.campusflow.exception.DuplicateRegistrationException;
import com.campusflow.exception.EventFullException;
import com.campusflow.exception.ResourceNotFoundException;
import com.campusflow.model.Event;
import com.campusflow.model.Registration;
import com.campusflow.model.Student;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Coordinates event registration, cancellation, duplicate prevention, capacity enforcement,
 * participant listings, and event popularity queries.
 */
public class RegistrationService {

    private final StudentService studentService;
    private final EventService eventService;

    private final Map<Integer, Registration> registrationsById = new HashMap<>();
    private final Map<Integer, List<Registration>> registrationsByEventId = new HashMap<>();
    private final Map<Integer, Set<Integer>> activeStudentIdsByEvent = new HashMap<>();
    private int nextId = 1;

    public RegistrationService(StudentService studentService, EventService eventService) {
        this.studentService = studentService;
        this.eventService = eventService;
    }

    /**
     * Registers a student for an event after validating student existence, event existence,
     * duplicate registration rules, and remaining event capacity.
     */
    public Registration registerForEvent(int studentId, int eventId) {
        studentService.getStudentById(studentId);
        Event event = eventService.getEventById(eventId);

        Set<Integer> activeStudentIds = activeStudentIdsByEvent.computeIfAbsent(eventId, k -> new HashSet<>());
        if (activeStudentIds.contains(studentId)) {
            throw new DuplicateRegistrationException(
                    "Student " + studentId + " is already registered for event " + eventId + ".");
        }

        if (activeStudentIds.size() >= event.getCapacity()) {
            throw new EventFullException(
                    "Event '" + event.getTitle() + "' has reached its full capacity of " + event.getCapacity() + ".");
        }

        Registration registration = findExistingRegistration(studentId, eventId);
        if (registration != null) {
            registration.setStatus(Registration.Status.CONFIRMED);
            registration.setRegisteredAt(LocalDateTime.now());
        } else {
            registration = new Registration(
                    nextId++,
                    studentId,
                    eventId,
                    Registration.Status.CONFIRMED,
                    LocalDateTime.now()
            );
            registrationsById.put(registration.getId(), registration);
            registrationsByEventId.computeIfAbsent(eventId, k -> new ArrayList<>()).add(registration);
        }

        activeStudentIds.add(studentId);
        return registration;
    }

    /**
     * Cancels an active registration for the specified student and event.
     */
    public Registration cancelRegistration(int studentId, int eventId) {
        studentService.getStudentById(studentId);
        eventService.getEventById(eventId);

        Registration activeRegistration = findActiveRegistration(studentId, eventId);
        if (activeRegistration == null) {
            throw new ResourceNotFoundException(
                    "No active registration found for student " + studentId + " and event " + eventId + ".");
        }

        activeRegistration.setStatus(Registration.Status.CANCELLED);
        Set<Integer> activeStudentIds = activeStudentIdsByEvent.get(eventId);
        if (activeStudentIds != null) {
            activeStudentIds.remove(studentId);
        }
        return activeRegistration;
    }

    /**
     * Returns the number of confirmed registrations for an event.
     */
    public int getConfirmedCount(int eventId) {
        eventService.getEventById(eventId);
        Set<Integer> activeStudentIds = activeStudentIdsByEvent.get(eventId);
        return activeStudentIds == null ? 0 : activeStudentIds.size();
    }

    /**
     * Returns the number of available seats remaining for an event.
     */
    public int getRemainingCapacity(int eventId) {
        Event event = eventService.getEventById(eventId);
        return Math.max(0, event.getCapacity() - getConfirmedCount(eventId));
    }

    /**
     * Returns all registration records (confirmed and cancelled) for a student.
     */
    public List<Registration> getRegistrationsForStudent(int studentId) {
        studentService.getStudentById(studentId);
        List<Registration> result = new ArrayList<>();
        for (Registration registration : registrationsById.values()) {
            if (registration.getStudentId() == studentId) {
                result.add(registration);
            }
        }
        return result;
    }

    /**
     * Returns all students with an active confirmed registration for the given event.
     */
    public List<Student> getRegisteredParticipants(int eventId) {
        eventService.getEventById(eventId);
        Set<Integer> activeStudentIds = activeStudentIdsByEvent.getOrDefault(eventId, Set.of());
        List<Student> participants = new ArrayList<>();
        for (Integer studentId : activeStudentIds) {
            participants.add(studentService.getStudentById(studentId));
        }
        return participants;
    }

    /**
     * Returns a map of event ID to confirmed participant count across all events.
     */
    public Map<Integer, Integer> getConfirmedCountsByEvent() {
        Map<Integer, Integer> counts = new HashMap<>();
        for (Event event : eventService.getAllEvents()) {
            counts.put(event.getId(), getConfirmedCount(event.getId()));
        }
        return counts;
    }

    /**
     * Finds the event with the highest number of confirmed registrations, if at least one exists.
     */
    public Optional<Event> getMostPopularEvent() {
        Map<Integer, Integer> counts = getConfirmedCountsByEvent();
        Event topEvent = null;
        int topCount = 0;

        for (Event event : eventService.getAllEvents()) {
            int count = counts.getOrDefault(event.getId(), 0);
            if (count > topCount) {
                topCount = count;
                topEvent = event;
            }
        }
        return Optional.ofNullable(topEvent);
    }

    private Registration findExistingRegistration(int studentId, int eventId) {
        List<Registration> eventRegistrations = registrationsByEventId.getOrDefault(eventId, List.of());
        for (Registration registration : eventRegistrations) {
            if (registration.getStudentId() == studentId) {
                return registration;
            }
        }
        return null;
    }

    private Registration findActiveRegistration(int studentId, int eventId) {
        Registration existing = findExistingRegistration(studentId, eventId);
        if (existing != null && existing.getStatus() == Registration.Status.CONFIRMED) {
            return existing;
        }
        return null;
    }
}
