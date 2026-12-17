package com.campusflow.service;

import com.campusflow.dao.AdminDAO;
import com.campusflow.dao.EventDAO;
import com.campusflow.dao.RegistrationDAO;
import com.campusflow.dao.StudentDAO;
import com.campusflow.exception.DuplicateRegistrationException;
import com.campusflow.exception.EventFullException;
import com.campusflow.exception.ResourceNotFoundException;
import com.campusflow.exception.ValidationException;
import com.campusflow.model.Admin;
import com.campusflow.model.Event;
import com.campusflow.model.Registration;
import com.campusflow.model.Student;
import com.campusflow.util.DatabaseConnection;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * In-memory DAO test doubles used by service-layer unit tests so business rules can be
 * verified quickly without requiring a live MySQL instance.
 */
final class InMemoryTestDaos {

    private InMemoryTestDaos() {
    }

    static class InMemoryStudentDAO extends StudentDAO {
        private final Map<Integer, Student> byId = new HashMap<>();
        private final Map<String, Student> byEmail = new HashMap<>();
        private int nextId = 1;

        InMemoryStudentDAO() {
            super(new DatabaseConnection(null, null, null));
        }

        @Override
        public Student save(Student student) {
            if (byEmail.containsKey(student.getEmail())) {
                throw new ValidationException("Duplicate email: " + student.getEmail());
            }
            student.setId(nextId++);
            if (student.getCreatedAt() == null) {
                student.setCreatedAt(LocalDateTime.now());
            }
            byId.put(student.getId(), student);
            byEmail.put(student.getEmail(), student);
            return student;
        }

        @Override
        public Optional<Student> findById(int id) {
            return Optional.ofNullable(byId.get(id));
        }

        @Override
        public Optional<Student> findByEmail(String email) {
            return Optional.ofNullable(byEmail.get(email));
        }

        @Override
        public List<Student> findAll() {
            return new ArrayList<>(byId.values());
        }
    }

    static class InMemoryAdminDAO extends AdminDAO {
        private final Map<Integer, Admin> byId = new HashMap<>();
        private final Map<String, Admin> byUsername = new HashMap<>();
        private int nextId = 1;

        InMemoryAdminDAO() {
            super(new DatabaseConnection(null, null, null));
        }

        @Override
        public Admin save(Admin admin) {
            admin.setId(nextId++);
            if (admin.getCreatedAt() == null) {
                admin.setCreatedAt(LocalDateTime.now());
            }
            byId.put(admin.getId(), admin);
            byUsername.put(admin.getUsername(), admin);
            return admin;
        }

        @Override
        public Optional<Admin> findById(int id) {
            return Optional.ofNullable(byId.get(id));
        }

        @Override
        public Optional<Admin> findByUsername(String username) {
            return Optional.ofNullable(byUsername.get(username));
        }

        @Override
        public long count() {
            return byId.size();
        }
    }

    static class InMemoryEventDAO extends EventDAO {
        private final Map<Integer, Event> byId = new HashMap<>();
        private int nextId = 1;

        InMemoryEventDAO() {
            super(new DatabaseConnection(null, null, null));
        }

        @Override
        public Event save(Event event) {
            event.setId(nextId++);
            if (event.getCreatedAt() == null) {
                event.setCreatedAt(LocalDateTime.now());
            }
            byId.put(event.getId(), event);
            return event;
        }

        @Override
        public Event update(Event event) {
            if (!byId.containsKey(event.getId())) {
                throw new ResourceNotFoundException("Event not found with ID: " + event.getId());
            }
            byId.put(event.getId(), event);
            return event;
        }

        @Override
        public Optional<Event> findById(int id) {
            return Optional.ofNullable(byId.get(id));
        }

        @Override
        public List<Event> findAll() {
            List<Event> events = new ArrayList<>(byId.values());
            events.sort(Comparator.comparing(Event::getEventDate).thenComparingInt(Event::getId));
            return events;
        }

        @Override
        public List<Event> search(String keyword) {
            String query = keyword.trim().toLowerCase();
            List<Event> matches = new ArrayList<>();
            for (Event event : findAll()) {
                if (contains(event.getTitle(), query)
                        || contains(event.getDescription(), query)
                        || contains(event.getVenue(), query)) {
                    matches.add(event);
                }
            }
            return matches;
        }

        private static boolean contains(String field, String query) {
            return field != null && field.toLowerCase().contains(query);
        }
    }

    static class InMemoryRegistrationDAO extends RegistrationDAO {
        private final InMemoryStudentDAO studentDAO;
        private final InMemoryEventDAO eventDAO;
        private final Map<Integer, Registration> byId = new HashMap<>();
        private final Map<Integer, List<Registration>> byEvent = new HashMap<>();
        private final Map<Integer, Set<Integer>> activeStudentsByEvent = new HashMap<>();
        private int nextId = 1;

        InMemoryRegistrationDAO(InMemoryStudentDAO studentDAO, InMemoryEventDAO eventDAO) {
            super(new DatabaseConnection(null, null, null));
            this.studentDAO = studentDAO;
            this.eventDAO = eventDAO;
        }

        @Override
        public Registration registerStudent(int studentId, int eventId) {
            studentDAO.findById(studentId)
                    .orElseThrow(() -> new ResourceNotFoundException("Student not found with ID: " + studentId));
            Event event = eventDAO.findById(eventId)
                    .orElseThrow(() -> new ResourceNotFoundException("Event not found with ID: " + eventId));

            Set<Integer> activeIds = activeStudentsByEvent.computeIfAbsent(eventId, k -> new HashSet<>());
            if (activeIds.contains(studentId)) {
                throw new DuplicateRegistrationException(
                        "Student " + studentId + " is already registered for event " + eventId + ".");
            }
            if (activeIds.size() >= event.getCapacity()) {
                throw new EventFullException(
                        "Event '" + event.getTitle() + "' has reached its full capacity of " + event.getCapacity() + ".");
            }

            Registration existing = findExisting(studentId, eventId);
            if (existing != null) {
                existing.setStatus(Registration.Status.CONFIRMED);
                existing.setRegisteredAt(LocalDateTime.now());
                activeIds.add(studentId);
                return existing;
            }

            Registration created = new Registration(
                    nextId++, studentId, eventId, Registration.Status.CONFIRMED, LocalDateTime.now());
            byId.put(created.getId(), created);
            byEvent.computeIfAbsent(eventId, k -> new ArrayList<>()).add(created);
            activeIds.add(studentId);
            return created;
        }

        @Override
        public Registration cancelRegistration(int studentId, int eventId) {
            studentDAO.findById(studentId)
                    .orElseThrow(() -> new ResourceNotFoundException("Student not found with ID: " + studentId));
            eventDAO.findById(eventId)
                    .orElseThrow(() -> new ResourceNotFoundException("Event not found with ID: " + eventId));

            Registration existing = findExisting(studentId, eventId);
            if (existing == null || existing.getStatus() != Registration.Status.CONFIRMED) {
                throw new ResourceNotFoundException(
                        "No active registration found for student " + studentId + " and event " + eventId + ".");
            }
            existing.setStatus(Registration.Status.CANCELLED);
            activeStudentsByEvent.getOrDefault(eventId, Set.of()).remove(studentId);
            return existing;
        }

        @Override
        public int countConfirmedByEventId(int eventId) {
            return activeStudentsByEvent.getOrDefault(eventId, Set.of()).size();
        }

        @Override
        public Map<Integer, Integer> countConfirmedGroupedByEvent() {
            Map<Integer, Integer> counts = new HashMap<>();
            for (Event event : eventDAO.findAll()) {
                counts.put(event.getId(), countConfirmedByEventId(event.getId()));
            }
            return counts;
        }

        @Override
        public List<Registration> findByStudentId(int studentId) {
            List<Registration> result = new ArrayList<>();
            for (Registration reg : byId.values()) {
                if (reg.getStudentId() == studentId) {
                    result.add(reg);
                }
            }
            return result;
        }

        @Override
        public List<Student> findConfirmedParticipantsByEventId(int eventId) {
            List<Student> participants = new ArrayList<>();
            for (Integer studentId : activeStudentsByEvent.getOrDefault(eventId, Set.of())) {
                studentDAO.findById(studentId).ifPresent(participants::add);
            }
            return participants;
        }

        @Override
        public Optional<Event> findMostPopularEvent() {
            Event topEvent = null;
            int topCount = 0;
            for (Event event : eventDAO.findAll()) {
                int count = countConfirmedByEventId(event.getId());
                if (count > topCount) {
                    topCount = count;
                    topEvent = event;
                }
            }
            return Optional.ofNullable(topEvent);
        }

        private Registration findExisting(int studentId, int eventId) {
            for (Registration reg : byEvent.getOrDefault(eventId, List.of())) {
                if (reg.getStudentId() == studentId) {
                    return reg;
                }
            }
            return null;
        }
    }
}
