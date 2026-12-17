package com.campusflow.dao;

import com.campusflow.exception.DataAccessException;
import com.campusflow.exception.ValidationException;
import com.campusflow.model.Admin;
import com.campusflow.util.DatabaseConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.Optional;

/**
 * JDBC Data Access Object for {@link Admin} persistence in MySQL.
 */
public class AdminDAO {

    private static final int MYSQL_DUPLICATE_KEY_ERROR = 1062;

    private final DatabaseConnection databaseConnection;

    public AdminDAO() {
        this(new DatabaseConnection());
    }

    public AdminDAO(DatabaseConnection databaseConnection) {
        this.databaseConnection = databaseConnection;
    }

    /**
     * Inserts a new administrator record and populates its generated ID.
     */
    public Admin save(Admin admin) {
        String sql = "INSERT INTO admins (username, name, email, password_hash) VALUES (?, ?, ?, ?)";
        try (Connection conn = databaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            stmt.setString(1, admin.getUsername());
            stmt.setString(2, admin.getName());
            stmt.setString(3, admin.getEmail());
            stmt.setString(4, admin.getPasswordHash());
            stmt.executeUpdate();

            try (ResultSet keys = stmt.getGeneratedKeys()) {
                if (keys.next()) {
                    admin.setId(keys.getInt(1));
                }
            }
            if (admin.getCreatedAt() == null) {
                admin.setCreatedAt(LocalDateTime.now());
            }
            return admin;
        } catch (SQLException ex) {
            if (ex.getErrorCode() == MYSQL_DUPLICATE_KEY_ERROR) {
                throw new ValidationException("Admin username or email already exists.");
            }
            throw new DataAccessException("Failed to save admin: " + ex.getMessage(), ex);
        }
    }

    /**
     * Finds an administrator by primary key ID.
     */
    public Optional<Admin> findById(int id) {
        String sql = "SELECT id, username, name, email, password_hash, created_at FROM admins WHERE id = ?";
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
            throw new DataAccessException("Failed to find admin by ID " + id + ": " + ex.getMessage(), ex);
        }
    }

    /**
     * Finds an administrator by unique username.
     */
    public Optional<Admin> findByUsername(String username) {
        String sql = "SELECT id, username, name, email, password_hash, created_at FROM admins WHERE username = ?";
        try (Connection conn = databaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, username);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
                return Optional.empty();
            }
        } catch (SQLException ex) {
            throw new DataAccessException("Failed to find admin by username: " + ex.getMessage(), ex);
        }
    }

    /**
     * Returns the total number of administrator rows in the database.
     */
    public long count() {
        String sql = "SELECT COUNT(*) FROM admins";
        try (Connection conn = databaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {

            return rs.next() ? rs.getLong(1) : 0L;
        } catch (SQLException ex) {
            throw new DataAccessException("Failed to count admins: " + ex.getMessage(), ex);
        }
    }

    private Admin mapRow(ResultSet rs) throws SQLException {
        Timestamp createdTs = rs.getTimestamp("created_at");
        return new Admin(
                rs.getInt("id"),
                rs.getString("username"),
                rs.getString("name"),
                rs.getString("email"),
                rs.getString("password_hash"),
                createdTs != null ? createdTs.toLocalDateTime() : null
        );
    }
}
