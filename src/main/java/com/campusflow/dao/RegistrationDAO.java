package com.campusflow.dao;

import com.campusflow.exception.CampusFlowException;
import com.campusflow.exception.DataAccessException;
import com.campusflow.exception.DuplicateRegistrationException;
import com.campusflow.exception.EventFullException;
import com.campusflow.exception.ResourceNotFoundException;
import com.campusflow.model.Event;
import com.campusflow.model.Registration;
import com.campusflow.model.Student;
import com.campusflow.util.DatabaseConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * JDBC Data Access Object for {@link Registration} operations, including
 * transaction-safe event registration with InnoDB row locking.
 */
public class RegistrationDAO {

    private static final int MYSQL_DUPLICATE_KEY_ERROR = 1062;

    private final DatabaseConnection databaseConnection;

    public RegistrationDAO() {
        this(new DatabaseConnection());
    }

    public RegistrationDAO(DatabaseConnection databaseConnection) {
        this.databaseConnection = databaseConnection;
    }

    /**
     * Atomically validates student/event existence, checks duplicate registrations, locks
     * the event row with {@code FOR UPDATE} to prevent concurrent overbooking, validates
     * remaining capacity, and inserts or reactivates the registration inside a transaction.
     */
    public Registration registerStudent(int studentId, int eventId) {
        Connection conn = null;
        boolean originalAutoCommit = true;
        int originalIsolation = Connection.TRANSACTION_REPEATABLE_READ;
        try {
            conn = databaseConnection.getConnection();
            originalAutoCommit = conn.getAutoCommit();
            originalIsolation = conn.getTransactionIsolation();
            conn.setTransactionIsolation(Connection.TRANSACTION_READ_COMMITTED);
            conn.setAutoCommit(false);

            EventLockInfo eventInfo = lockEventForUpdate(conn, eventId);
            ensureStudentExists(conn, studentId);

            Registration existing = findRegistrationForUpdate(conn, studentId, eventId);
            if (existing != null && existing.getStatus() == Registration.Status.CONFIRMED) {
                throw new DuplicateRegistrationException(
                        "Student " + studentId + " is already registered for event " + eventId + ".");
            }

            int confirmedCount = countConfirmedForUpdate(conn, eventId);
            if (confirmedCount >= eventInfo.capacity) {
                throw new EventFullException(
                        "Event '" + eventInfo.title + "' has reached its full capacity of " + eventInfo.capacity + ".");
            }

            int registrationId;
            if (existing != null) {
                reactivateRegistration(conn, existing.getId());
                registrationId = existing.getId();
            } else {
                registrationId = insertConfirmedRegistration(conn, studentId, eventId);
            }

            Registration persisted = loadRegistrationById(conn, registrationId);
            conn.commit();
            return persisted;
        } catch (CampusFlowException ex) {
            rollbackQuietly(conn);
            throw ex;
        } catch (SQLException ex) {
            rollbackQuietly(conn);
            if (ex.getErrorCode() == MYSQL_DUPLICATE_KEY_ERROR) {
                throw new DuplicateRegistrationException(
                        "Student " + studentId + " is already registered for event " + eventId + ".");
            }
            throw new DataAccessException("Failed to register student for event: " + ex.getMessage(), ex);
        } finally {
            closeConnection(conn, originalAutoCommit, originalIsolation);
        }
    }

    /**
     * Cancels an active confirmed registration within a transaction.
     */
    public Registration cancelRegistration(int studentId, int eventId) {
        Connection conn = null;
        boolean originalAutoCommit = true;
        try {
            conn = databaseConnection.getConnection();
            originalAutoCommit = conn.getAutoCommit();
            conn.setAutoCommit(false);

            ensureStudentExists(conn, studentId);
            ensureEventExists(conn, eventId);

            Registration existing = findRegistrationForUpdate(conn, studentId, eventId);
            if (existing == null || existing.getStatus() != Registration.Status.CONFIRMED) {
                throw new ResourceNotFoundException(
                        "No active registration found for student " + studentId + " and event " + eventId + ".");
            }

            String sql = "UPDATE registrations SET status = 'CANCELLED' WHERE id = ?";
            try (PreparedStatement stmt = conn.prepareStatement(sql)) {
                stmt.setInt(1, existing.getId());
                stmt.executeUpdate();
            }

            Registration updated = loadRegistrationById(conn, existing.getId());
            conn.commit();
            return updated;
        } catch (CampusFlowException ex) {
            rollbackQuietly(conn);
            throw ex;
        } catch (SQLException ex) {
            rollbackQuietly(conn);
            throw new DataAccessException("Failed to cancel registration: " + ex.getMessage(), ex);
        } finally {
            closeConnection(conn, originalAutoCommit, null);
        }
    }

    /**
     * Counts active confirmed registrations for an event.
     */
    public int countConfirmedByEventId(int eventId) {
        String sql = "SELECT COUNT(*) FROM registrations WHERE event_id = ? AND status = 'CONFIRMED'";
        try (Connection conn = databaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, eventId);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        } catch (SQLException ex) {
            throw new DataAccessException("Failed to count confirmed registrations: " + ex.getMessage(), ex);
        }
    }

    /**
     * Returns confirmed registration counts grouped by event ID.
     */
    public Map<Integer, Integer> countConfirmedGroupedByEvent() {
        String sql = "SELECT event_id, COUNT(*) AS total FROM registrations "
                + "WHERE status = 'CONFIRMED' GROUP BY event_id";
        Map<Integer, Integer> counts = new HashMap<>();
        try (Connection conn = databaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {

            while (rs.next()) {
                counts.put(rs.getInt("event_id"), rs.getInt("total"));
            }
            return counts;
        } catch (SQLException ex) {
            throw new DataAccessException("Failed to group registration counts: " + ex.getMessage(), ex);
        }
    }

    /**
     * Returns all registration records (confirmed and cancelled) for a student.
     */
    public List<Registration> findByStudentId(int studentId) {
        String sql = "SELECT id, student_id, event_id, status, registered_at "
                + "FROM registrations WHERE student_id = ? ORDER BY registered_at DESC, id DESC";
        List<Registration> registrations = new ArrayList<>();
        try (Connection conn = databaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, studentId);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    registrations.add(mapRow(rs));
                }
            }
            return registrations;
        } catch (SQLException ex) {
            throw new DataAccessException("Failed to load registrations for student " + studentId + ": " + ex.getMessage(), ex);
        }
    }

    /**
     * Returns all students with an active confirmed registration for an event.
     */
    public List<Student> findConfirmedParticipantsByEventId(int eventId) {
        String sql = "SELECT s.id, s.name, s.email, s.password_hash, s.department, s.created_at "
                + "FROM students s "
                + "INNER JOIN registrations r ON r.student_id = s.id "
                + "WHERE r.event_id = ? AND r.status = 'CONFIRMED' "
                + "ORDER BY r.registered_at ASC, s.id ASC";
        List<Student> participants = new ArrayList<>();
        try (Connection conn = databaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, eventId);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    participants.add(StudentDAO.mapRow(rs));
                }
            }
            return participants;
        } catch (SQLException ex) {
            throw new DataAccessException("Failed to load participants for event " + eventId + ": " + ex.getMessage(), ex);
        }
    }

    /**
     * Returns the event with the highest number of confirmed registrations, if any exist.
     */
    public Optional<Event> findMostPopularEvent() {
        String sql = "SELECT e.id, e.title, e.description, e.venue, e.event_date, "
                + "e.capacity, e.created_by_admin_id, e.created_at "
                + "FROM events e "
                + "INNER JOIN registrations r ON r.event_id = e.id "
                + "WHERE r.status = 'CONFIRMED' "
                + "GROUP BY e.id, e.title, e.description, e.venue, e.event_date, "
                + "e.capacity, e.created_by_admin_id, e.created_at "
                + "ORDER BY COUNT(r.id) DESC, e.event_date ASC, e.id ASC "
                + "LIMIT 1";
        try (Connection conn = databaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {

            if (rs.next()) {
                return Optional.of(EventDAO.mapRow(rs));
            }
            return Optional.empty();
        } catch (SQLException ex) {
            throw new DataAccessException("Failed to find most popular event: " + ex.getMessage(), ex);
        }
    }

    private void ensureStudentExists(Connection conn, int studentId) throws SQLException {
        String sql = "SELECT id FROM students WHERE id = ?";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, studentId);
            try (ResultSet rs = stmt.executeQuery()) {
                if (!rs.next()) {
                    throw new ResourceNotFoundException("Student not found with ID: " + studentId);
                }
            }
        }
    }

    private void ensureEventExists(Connection conn, int eventId) throws SQLException {
        String sql = "SELECT id FROM events WHERE id = ?";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, eventId);
            try (ResultSet rs = stmt.executeQuery()) {
                if (!rs.next()) {
                    throw new ResourceNotFoundException("Event not found with ID: " + eventId);
                }
            }
        }
    }

    private EventLockInfo lockEventForUpdate(Connection conn, int eventId) throws SQLException {
        String sql = "SELECT title, capacity FROM events WHERE id = ? FOR UPDATE";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, eventId);
            try (ResultSet rs = stmt.executeQuery()) {
                if (!rs.next()) {
                    throw new ResourceNotFoundException("Event not found with ID: " + eventId);
                }
                return new EventLockInfo(rs.getString("title"), rs.getInt("capacity"));
            }
        }
    }

    private Registration findRegistrationForUpdate(Connection conn, int studentId, int eventId) throws SQLException {
        String sql = "SELECT id, student_id, event_id, status, registered_at "
                + "FROM registrations WHERE student_id = ? AND event_id = ? FOR UPDATE";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, studentId);
            stmt.setInt(2, eventId);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return mapRow(rs);
                }
                return null;
            }
        }
    }

    private int countConfirmedForUpdate(Connection conn, int eventId) throws SQLException {
        String sql = "SELECT COUNT(*) FROM registrations WHERE event_id = ? AND status = 'CONFIRMED' FOR UPDATE";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, eventId);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    private void reactivateRegistration(Connection conn, int registrationId) throws SQLException {
        String sql = "UPDATE registrations SET status = 'CONFIRMED', registered_at = CURRENT_TIMESTAMP WHERE id = ?";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, registrationId);
            stmt.executeUpdate();
        }
    }

    private int insertConfirmedRegistration(Connection conn, int studentId, int eventId) throws SQLException {
        String sql = "INSERT INTO registrations (student_id, event_id, status) VALUES (?, ?, 'CONFIRMED')";
        try (PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            stmt.setInt(1, studentId);
            stmt.setInt(2, eventId);
            stmt.executeUpdate();
            try (ResultSet keys = stmt.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getInt(1);
                }
            }
        }
        throw new DataAccessException("Failed to retrieve generated registration ID.");
    }

    private Registration loadRegistrationById(Connection conn, int registrationId) throws SQLException {
        String sql = "SELECT id, student_id, event_id, status, registered_at FROM registrations WHERE id = ?";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, registrationId);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return mapRow(rs);
                }
            }
        }
        throw new DataAccessException("Failed to load registration ID: " + registrationId);
    }

    private static Registration mapRow(ResultSet rs) throws SQLException {
        Timestamp registeredTs = rs.getTimestamp("registered_at");
        return new Registration(
                rs.getInt("id"),
                rs.getInt("student_id"),
                rs.getInt("event_id"),
                Registration.Status.valueOf(rs.getString("status")),
                registeredTs != null ? registeredTs.toLocalDateTime() : null
        );
    }

    private static void rollbackQuietly(Connection conn) {
        if (conn != null) {
            try {
                conn.rollback();
            } catch (SQLException ignored) {
                // Preserve original exception when rollback also fails.
            }
        }
    }

    private static void closeConnection(Connection conn, boolean originalAutoCommit, Integer originalIsolation) {
        if (conn != null) {
            if (originalIsolation != null) {
                try {
                    conn.setTransactionIsolation(originalIsolation);
                } catch (SQLException ignored) {
                    // Connection is about to be closed.
                }
            }
            try {
                conn.setAutoCommit(originalAutoCommit);
            } catch (SQLException ignored) {
                // Connection is about to be closed.
            }
            try {
                conn.close();
            } catch (SQLException ignored) {
                // Ignore close errors in finally block.
            }
        }
    }

    private record EventLockInfo(String title, int capacity) {
    }
}
