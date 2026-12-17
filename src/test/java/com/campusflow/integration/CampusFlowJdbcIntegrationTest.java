package com.campusflow.integration;

import com.campusflow.dao.AdminDAO;
import com.campusflow.dao.EventDAO;
import com.campusflow.dao.RegistrationDAO;
import com.campusflow.dao.StudentDAO;
import com.campusflow.exception.DuplicateRegistrationException;
import com.campusflow.exception.EventFullException;
import com.campusflow.model.Admin;
import com.campusflow.model.Event;
import com.campusflow.model.Registration;
import com.campusflow.model.Student;
import com.campusflow.service.AdminService;
import com.campusflow.service.EventService;
import com.campusflow.service.RegistrationService;
import com.campusflow.service.StudentService;
import com.campusflow.util.DatabaseConnection;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * JDBC integration tests running against a dedicated {@code campusflow_test} MySQL database.
 */
class CampusFlowJdbcIntegrationTest {

    private static DatabaseConnection testDb;

    private StudentService studentService;
    private AdminService adminService;
    private EventService eventService;
    private RegistrationService registrationService;
    private Admin admin;

    @BeforeAll
    static void initTestDatabase() throws SQLException {
        DatabaseConnection base = new DatabaseConnection();
        if (!base.isConfigured()) {
            throw new IllegalStateException(
                    "Configure db.properties or CAMPUSFLOW_DB_* env vars to run MySQL integration tests.");
        }

        String testUrl = resolveTestDatabaseUrl(base.getUrl());
        String user = System.getenv(DatabaseConnection.ENV_DB_USER) != null
                ? System.getenv(DatabaseConnection.ENV_DB_USER)
                : base.getUsername();
        String password = System.getenv(DatabaseConnection.ENV_DB_PASSWORD) != null
                ? System.getenv(DatabaseConnection.ENV_DB_PASSWORD)
                : resolvePasswordFromBase();

        String serverUrl = stripDatabaseName(testUrl);
        try (Connection rootConn = DriverManager.getConnection(serverUrl, user, password);
             Statement stmt = rootConn.createStatement()) {
            stmt.executeUpdate("CREATE DATABASE IF NOT EXISTS campusflow_test CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci");
        }

        testDb = new DatabaseConnection(testUrl, user, password);
        try (Connection conn = testDb.getConnection();
             Statement stmt = conn.createStatement()) {
            stmt.executeUpdate("""
                    CREATE TABLE IF NOT EXISTS admins (
                        id INT AUTO_INCREMENT PRIMARY KEY,
                        username VARCHAR(50) NOT NULL,
                        name VARCHAR(100) NOT NULL,
                        email VARCHAR(150) NOT NULL,
                        password_hash VARCHAR(255) NOT NULL,
                        created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
                        CONSTRAINT uq_admins_username UNIQUE (username),
                        CONSTRAINT uq_admins_email UNIQUE (email)
                    ) ENGINE=InnoDB
                    """);
            stmt.executeUpdate("""
                    CREATE TABLE IF NOT EXISTS students (
                        id INT AUTO_INCREMENT PRIMARY KEY,
                        name VARCHAR(100) NOT NULL,
                        email VARCHAR(150) NOT NULL,
                        password_hash VARCHAR(255) NOT NULL,
                        department VARCHAR(100) NOT NULL,
                        created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
                        CONSTRAINT uq_students_email UNIQUE (email),
                        INDEX idx_students_department (department)
                    ) ENGINE=InnoDB
                    """);
            stmt.executeUpdate("""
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
                            REFERENCES admins (id) ON DELETE RESTRICT ON UPDATE CASCADE,
                        INDEX idx_events_event_date (event_date),
                        INDEX idx_events_title (title)
                    ) ENGINE=InnoDB
                    """);
            stmt.executeUpdate("""
                    CREATE TABLE IF NOT EXISTS registrations (
                        id INT AUTO_INCREMENT PRIMARY KEY,
                        student_id INT NOT NULL,
                        event_id INT NOT NULL,
                        status ENUM('CONFIRMED', 'CANCELLED') NOT NULL DEFAULT 'CONFIRMED',
                        registered_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
                        CONSTRAINT uq_registrations_student_event UNIQUE (student_id, event_id),
                        CONSTRAINT fk_registrations_student FOREIGN KEY (student_id)
                            REFERENCES students (id) ON DELETE CASCADE ON UPDATE CASCADE,
                        CONSTRAINT fk_registrations_event FOREIGN KEY (event_id)
                            REFERENCES events (id) ON DELETE CASCADE ON UPDATE CASCADE,
                        INDEX idx_registrations_event_status (event_id, status),
                        INDEX idx_registrations_student_status (student_id, status)
                    ) ENGINE=InnoDB
                    """);
        }
    }

    @BeforeEach
    void resetTestTables() throws SQLException {
        try (Connection conn = testDb.getConnection();
             Statement stmt = conn.createStatement()) {
            stmt.executeUpdate("SET FOREIGN_KEY_CHECKS = 0");
            stmt.executeUpdate("TRUNCATE TABLE registrations");
            stmt.executeUpdate("TRUNCATE TABLE events");
            stmt.executeUpdate("TRUNCATE TABLE students");
            stmt.executeUpdate("TRUNCATE TABLE admins");
            stmt.executeUpdate("SET FOREIGN_KEY_CHECKS = 1");
        }

        studentService = new StudentService(new StudentDAO(testDb));
        adminService = new AdminService(new AdminDAO(testDb));
        adminService.ensureDefaultAdminExists();
        admin = adminService.login("admin", "admin123");
        eventService = new EventService(new EventDAO(testDb), adminService);
        registrationService = new RegistrationService(studentService, eventService, new RegistrationDAO(testDb));
    }

    @Test
    void verifiesDatabaseConnectivity() {
        assertTrue(testDb.testConnection());
    }

    @Test
    void persistsStudentsAndSurvivesServiceRestart() {
        Student saved = studentService.registerStudent(
                "Meera Nair", "meera@campus.edu", "SecurePass1!", "Computer Science");
        assertTrue(saved.getId() > 0);

        // New DAO/service instances simulate restarting the application.
        StudentService freshService = new StudentService(new StudentDAO(testDb));
        Student loaded = freshService.getStudentById(saved.getId());
        assertEquals("Meera Nair", loaded.getName());
        assertEquals("meera@campus.edu", loaded.getEmail());

        Student loggedIn = freshService.login("meera@campus.edu", "SecurePass1!");
        assertEquals(saved.getId(), loggedIn.getId());
    }

    @Test
    void persistsUpdatesAndSearchesEvents() {
        LocalDateTime eventDate = LocalDateTime.now().plusDays(14).withNano(0);
        Event created = eventService.createEvent(
                "Cloud Native Summit", "Kubernetes and containers", "Main Hall", eventDate, 40, admin.getId());

        Event updated = eventService.updateEvent(
                created.getId(), "Cloud Native Summit 2027", "Updated track", "Auditorium B", eventDate.plusDays(1), 60, 0);

        EventService freshEventService = new EventService(new EventDAO(testDb), adminService);
        Event reloaded = freshEventService.getEventById(updated.getId());
        assertEquals("Cloud Native Summit 2027", reloaded.getTitle());
        assertEquals("Auditorium B", reloaded.getVenue());
        assertEquals(60, reloaded.getCapacity());

        List<Event> found = freshEventService.searchEvents("Auditorium");
        assertEquals(1, found.size());
        assertEquals(created.getId(), found.get(0).getId());
    }

    @Test
    void persistsRegistrationsPreventsDuplicatesAndFindsMostPopular() {
        Student s1 = studentService.registerStudent("Student One", "s1@campus.edu", "pass123", "CS");
        Student s2 = studentService.registerStudent("Student Two", "s2@campus.edu", "pass123", "IT");
        LocalDateTime date = LocalDateTime.now().plusDays(10).withNano(0);

        Event e1 = eventService.createEvent("AI Lab", "Deep learning", "Lab 1", date, 10, admin.getId());
        Event e2 = eventService.createEvent("Hack Night", "Coding", "Hall 2", date.plusDays(1), 10, admin.getId());

        Registration r1 = registrationService.registerForEvent(s1.getId(), e2.getId());
        registrationService.registerForEvent(s2.getId(), e2.getId());
        registrationService.registerForEvent(s1.getId(), e1.getId());

        assertEquals(Registration.Status.CONFIRMED, r1.getStatus());
        assertThrows(DuplicateRegistrationException.class, () ->
                registrationService.registerForEvent(s1.getId(), e2.getId()));

        RegistrationService freshRegService = new RegistrationService(
                new StudentService(new StudentDAO(testDb)),
                new EventService(new EventDAO(testDb), adminService),
                new RegistrationDAO(testDb)
        );
        assertEquals(2, freshRegService.getConfirmedCount(e2.getId()));
        assertEquals(2, freshRegService.getRegisteredParticipants(e2.getId()).size());

        Optional<Event> popular = freshRegService.getMostPopularEvent();
        assertTrue(popular.isPresent());
        assertEquals(e2.getId(), popular.get().getId());
    }

    @Test
    void enforcesCapacityValidationAndPreventsConcurrentOverbooking() throws Exception {
        LocalDateTime date = LocalDateTime.now().plusDays(5).withNano(0);
        Event singleSeatEvent = eventService.createEvent(
                "Exclusive Seminar", "Limited seats", "Room 10", date, 1, admin.getId());

        List<Student> students = new ArrayList<>();
        for (int i = 1; i <= 4; i++) {
            students.add(studentService.registerStudent(
                    "Concurrent " + i, "c" + i + "@campus.edu", "pass123", "CS"));
        }

        ExecutorService pool = Executors.newFixedThreadPool(4);
        CountDownLatch ready = new CountDownLatch(4);
        CountDownLatch start = new CountDownLatch(1);
        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger fullCount = new AtomicInteger(0);

        List<Future<?>> futures = new ArrayList<>();
        for (Student student : students) {
            futures.add(pool.submit(() -> {
                ready.countDown();
                start.await();
                try {
                    registrationService.registerForEvent(student.getId(), singleSeatEvent.getId());
                    successCount.incrementAndGet();
                } catch (EventFullException ex) {
                    fullCount.incrementAndGet();
                }
                return null;
            }));
        }

        ready.await();
        start.countDown();
        for (Future<?> future : futures) {
            future.get();
        }
        pool.shutdown();

        assertEquals(1, successCount.get());
        assertEquals(3, fullCount.get());
        assertEquals(1, registrationService.getConfirmedCount(singleSeatEvent.getId()));
    }

    @Test
    void cancelsRegistrationFreesCapacityAndAllowsReRegistration() {
        Student s1 = studentService.registerStudent("Alex", "alex@campus.edu", "pass123", "ME");
        Student s2 = studentService.registerStudent("Blake", "blake@campus.edu", "pass123", "ME");
        LocalDateTime date = LocalDateTime.now().plusDays(6).withNano(0);
        Event event = eventService.createEvent("CAD Workshop", "Design", "Room 2", date, 1, admin.getId());

        registrationService.registerForEvent(s1.getId(), event.getId());
        assertThrows(EventFullException.class, () ->
                registrationService.registerForEvent(s2.getId(), event.getId()));

        Registration cancelled = registrationService.cancelRegistration(s1.getId(), event.getId());
        assertEquals(Registration.Status.CANCELLED, cancelled.getStatus());
        assertEquals(1, registrationService.getRemainingCapacity(event.getId()));

        // s2 takes the freed seat, then cancels so s1 can re-register.
        registrationService.registerForEvent(s2.getId(), event.getId());
        registrationService.cancelRegistration(s2.getId(), event.getId());

        Registration reRegistered = registrationService.registerForEvent(s1.getId(), event.getId());
        assertEquals(Registration.Status.CONFIRMED, reRegistered.getStatus());
        assertEquals(1, registrationService.getConfirmedCount(event.getId()));
    }

    private static String resolveTestDatabaseUrl(String baseUrl) {
        String explicitTestUrl = System.getenv("CAMPUSFLOW_TEST_DB_URL");
        if (explicitTestUrl != null && !explicitTestUrl.isBlank()) {
            return explicitTestUrl.trim();
        }
        int queryIdx = baseUrl.indexOf('?');
        String baseWithoutQuery = queryIdx >= 0 ? baseUrl.substring(0, queryIdx) : baseUrl;
        String query = queryIdx >= 0 ? baseUrl.substring(queryIdx) : "";
        int lastSlash = baseWithoutQuery.lastIndexOf('/');
        String prefix = lastSlash >= 0 ? baseWithoutQuery.substring(0, lastSlash + 1) : baseWithoutQuery + "/";
        return prefix + "campusflow_test" + query;
    }

    private static String stripDatabaseName(String jdbcUrl) {
        int queryIdx = jdbcUrl.indexOf('?');
        String withoutQuery = queryIdx >= 0 ? jdbcUrl.substring(0, queryIdx) : jdbcUrl;
        String query = queryIdx >= 0 ? jdbcUrl.substring(queryIdx) : "";
        int schemeEnd = withoutQuery.indexOf("://");
        int slashAfterHost = withoutQuery.indexOf('/', schemeEnd + 3);
        String hostPart = slashAfterHost >= 0 ? withoutQuery.substring(0, slashAfterHost + 1) : withoutQuery + "/";
        return hostPart + query;
    }

    private static String resolvePasswordFromBase() {
        java.util.Properties props = new java.util.Properties();
        java.nio.file.Path path = java.nio.file.Path.of(DatabaseConnection.DEFAULT_CONFIG_FILE);
        if (java.nio.file.Files.isRegularFile(path)) {
            try (java.io.InputStream in = java.nio.file.Files.newInputStream(path)) {
                props.load(in);
                return props.getProperty("db.password");
            } catch (java.io.IOException ex) {
                throw new IllegalStateException("Failed to read db.properties", ex);
            }
        }
        return null;
    }
}
