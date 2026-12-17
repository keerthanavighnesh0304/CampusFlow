package com.campusflow.dao;

import com.campusflow.exception.DataAccessException;
import com.campusflow.exception.ValidationException;
import com.campusflow.model.Student;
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
 * JDBC Data Access Object for {@link Student} persistence in MySQL.
 */
public class StudentDAO {

    private static final int MYSQL_DUPLICATE_KEY_ERROR = 1062;

    private final DatabaseConnection databaseConnection;

    public StudentDAO() {
        this(new DatabaseConnection());
    }

    public StudentDAO(DatabaseConnection databaseConnection) {
        this.databaseConnection = databaseConnection;
    }

    /**
     * Inserts a new student record and populates its generated ID and timestamp.
     */
    public Student save(Student student) {
        String sql = "INSERT INTO students (name, email, password_hash, department) VALUES (?, ?, ?, ?)";
        try (Connection conn = databaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            stmt.setString(1, student.getName());
            stmt.setString(2, student.getEmail());
            stmt.setString(3, student.getPasswordHash());
            stmt.setString(4, student.getDepartment());
            stmt.executeUpdate();

            try (ResultSet keys = stmt.getGeneratedKeys()) {
                if (keys.next()) {
                    student.setId(keys.getInt(1));
                }
            }
            if (student.getCreatedAt() == null) {
                student.setCreatedAt(LocalDateTime.now());
            }
            return student;
        } catch (SQLException ex) {
            if (ex.getErrorCode() == MYSQL_DUPLICATE_KEY_ERROR) {
                throw new ValidationException("A student with email '" + student.getEmail() + "' is already registered.");
            }
            throw new DataAccessException("Failed to save student: " + ex.getMessage(), ex);
        }
    }

    /**
     * Finds a student by primary key ID.
     */
    public Optional<Student> findById(int id) {
        String sql = "SELECT id, name, email, password_hash, department, created_at FROM students WHERE id = ?";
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
            throw new DataAccessException("Failed to find student by ID " + id + ": " + ex.getMessage(), ex);
        }
    }

    /**
     * Finds a student by unique normalized email address.
     */
    public Optional<Student> findByEmail(String email) {
        String sql = "SELECT id, name, email, password_hash, department, created_at FROM students WHERE email = ?";
        try (Connection conn = databaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, email);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
                return Optional.empty();
            }
        } catch (SQLException ex) {
            throw new DataAccessException("Failed to find student by email: " + ex.getMessage(), ex);
        }
    }

    /**
     * Returns all students ordered by ID.
     */
    public List<Student> findAll() {
        String sql = "SELECT id, name, email, password_hash, department, created_at FROM students ORDER BY id ASC";
        List<Student> students = new ArrayList<>();
        try (Connection conn = databaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {

            while (rs.next()) {
                students.add(mapRow(rs));
            }
            return students;
        } catch (SQLException ex) {
            throw new DataAccessException("Failed to list students: " + ex.getMessage(), ex);
        }
    }

    static Student mapRow(ResultSet rs) throws SQLException {
        Timestamp createdTs = rs.getTimestamp("created_at");
        return new Student(
                rs.getInt("id"),
                rs.getString("name"),
                rs.getString("email"),
                rs.getString("password_hash"),
                rs.getString("department"),
                createdTs != null ? createdTs.toLocalDateTime() : null
        );
    }
}
