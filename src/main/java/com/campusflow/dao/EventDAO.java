package com.campusflow.dao;

import com.campusflow.exception.DataAccessException;
import com.campusflow.exception.ResourceNotFoundException;
import com.campusflow.model.Event;
import com.campusflow.util.DatabaseConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * JDBC Data Access Object for {@link Event} persistence in MySQL.
 */
public class EventDAO {

    private final DatabaseConnection databaseConnection;

    public EventDAO() {
        this(new DatabaseConnection());
    }

    public EventDAO(DatabaseConnection databaseConnection) {
        this.databaseConnection = databaseConnection;
    }

    /**
     * Inserts a new event record and populates its generated ID.
     */
    public Event save(Event event) {
        String sql = "INSERT INTO events (title, description, venue, event_date, capacity, created_by_admin_id) "
                + "VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection conn = databaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            stmt.setString(1, event.getTitle());
            stmt.setString(2, event.getDescription());
            stmt.setString(3, event.getVenue());
            stmt.setTimestamp(4, Timestamp.valueOf(event.getEventDate()));
            stmt.setInt(5, event.getCapacity());
            stmt.setInt(6, event.getCreatedByAdminId());
            stmt.executeUpdate();

            try (ResultSet keys = stmt.getGeneratedKeys()) {
                if (keys.next()) {
                    event.setId(keys.getInt(1));
                }
            }
            if (event.getCreatedAt() == null) {
                event.setCreatedAt(LocalDateTime.now());
            }
            return event;
        } catch (SQLException ex) {
            throw new DataAccessException("Failed to save event: " + ex.getMessage(), ex);
        }
    }

    /**
     * Updates an existing event record in MySQL.
     */
    public Event update(Event event) {
        String sql = "UPDATE events SET title = ?, description = ?, venue = ?, event_date = ?, capacity = ? "
                + "WHERE id = ?";
        try (Connection conn = databaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, event.getTitle());
            stmt.setString(2, event.getDescription());
            stmt.setString(3, event.getVenue());
            stmt.setTimestamp(4, Timestamp.valueOf(event.getEventDate()));
            stmt.setInt(5, event.getCapacity());
            stmt.setInt(6, event.getId());

            int updatedRows = stmt.executeUpdate();
            if (updatedRows == 0) {
                throw new ResourceNotFoundException("Event not found with ID: " + event.getId());
            }
            return event;
        } catch (SQLException ex) {
            throw new DataAccessException("Failed to update event " + event.getId() + ": " + ex.getMessage(), ex);
        }
    }

    /**
     * Finds an event by primary key ID.
     */
    public Optional<Event> findById(int id) {
        String sql = "SELECT id, title, description, venue, event_date, capacity, created_by_admin_id, created_at "
                + "FROM events WHERE id = ?";
        try (Connection conn = databaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, id);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
                return Optional.empty();
            }
        } catch (SQLException ex) {
            throw new DataAccessException("Failed to find event by ID " + id + ": " + ex.getMessage(), ex);
        }
    }

    /**
     * Returns all events ordered chronologically by event date and then ID.
     */
    public List<Event> findAll() {
        String sql = "SELECT id, title, description, venue, event_date, capacity, created_by_admin_id, created_at "
                + "FROM events ORDER BY event_date ASC, id ASC";
        List<Event> events = new ArrayList<>();
        try (Connection conn = databaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {

            while (rs.next()) {
                events.add(mapRow(rs));
            }
            return events;
        } catch (SQLException ex) {
            throw new DataAccessException("Failed to list events: " + ex.getMessage(), ex);
        }
    }

    /**
     * Searches events case-insensitively across title, description, and venue.
     */
    public List<Event> search(String keyword) {
        String escaped = escapeLike(keyword.trim().toLowerCase());
        String pattern = "%" + escaped + "%";
        String sql = "SELECT id, title, description, venue, event_date, capacity, created_by_admin_id, created_at "
                + "FROM events "
                + "WHERE LOWER(title) LIKE ? ESCAPE '\\\\' "
                + "OR LOWER(COALESCE(description, '')) LIKE ? ESCAPE '\\\\' "
                + "OR LOWER(venue) LIKE ? ESCAPE '\\\\' "
                + "ORDER BY event_date ASC, id ASC";

        List<Event> matches = new ArrayList<>();
        try (Connection conn = databaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, pattern);
            stmt.setString(2, pattern);
            stmt.setString(3, pattern);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    matches.add(mapRow(rs));
                }
            }
            return matches;
        } catch (SQLException ex) {
            throw new DataAccessException("Failed to search events: " + ex.getMessage(), ex);
        }
    }

    static Event mapRow(ResultSet rs) throws SQLException {
        Timestamp eventTs = rs.getTimestamp("event_date");
        Timestamp createdTs = rs.getTimestamp("created_at");
        return new Event(
                rs.getInt("id"),
                rs.getString("title"),
                rs.getString("description"),
                rs.getString("venue"),
                eventTs != null ? eventTs.toLocalDateTime() : null,
                rs.getInt("capacity"),
                rs.getInt("created_by_admin_id"),
                createdTs != null ? createdTs.toLocalDateTime() : null
        );
    }

    private static String escapeLike(String input) {
        return input
                .replace("\\", "\\\\")
                .replace("%", "\\%")
                .replace("_", "\\_");
    }
}
