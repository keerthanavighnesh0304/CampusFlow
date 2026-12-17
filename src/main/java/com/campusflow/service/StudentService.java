package com.campusflow.service;

import com.campusflow.exception.AuthenticationException;
import com.campusflow.exception.ResourceNotFoundException;
import com.campusflow.exception.ValidationException;
import com.campusflow.model.Student;
import com.campusflow.util.PasswordUtil;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Handles student registration, authentication, and lookup using in-memory collections.
 */
public class StudentService {

    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");
    private static final int MIN_PASSWORD_LENGTH = 6;

    private final Map<Integer, Student> studentsById = new HashMap<>();
    private final Map<String, Student> studentsByEmail = new HashMap<>();
    private int nextId = 1;

    /**
     * Registers a new student after validating profile fields and email uniqueness.
     */
    public Student registerStudent(String name, String email, String password, String department) {
        String cleanName = requireNonBlank(name, "Student name");
        String normalizedEmail = normalizeAndValidateEmail(email);
        validatePassword(password);
        String cleanDepartment = requireNonBlank(department, "Department");

        if (studentsByEmail.containsKey(normalizedEmail)) {
            throw new ValidationException("A student with email '" + normalizedEmail + "' is already registered.");
        }

        Student student = new Student(
                nextId++,
                cleanName,
                normalizedEmail,
                PasswordUtil.hash(password),
                cleanDepartment,
                LocalDateTime.now()
        );
        studentsById.put(student.getId(), student);
        studentsByEmail.put(normalizedEmail, student);
        return student;
    }

    /**
     * Authenticates a student by email and raw password.
     */
    public Student login(String email, String password) {
        if (email == null || email.isBlank() || password == null || password.isBlank()) {
            throw new AuthenticationException("Email and password are required.");
        }

        String normalizedEmail = email.trim().toLowerCase();
        Student student = studentsByEmail.get(normalizedEmail);
        if (student == null || !PasswordUtil.verify(password, student.getPasswordHash())) {
            throw new AuthenticationException("Invalid student email or password.");
        }
        return student;
    }

    /**
     * Finds a student by ID or throws ResourceNotFoundException if absent.
     */
    public Student getStudentById(int studentId) {
        if (studentId <= 0) {
            throw new ResourceNotFoundException("Student ID must be positive: " + studentId);
        }
        Student student = studentsById.get(studentId);
        if (student == null) {
            throw new ResourceNotFoundException("Student not found with ID: " + studentId);
        }
        return student;
    }

    /**
     * Returns all registered students.
     */
    public List<Student> getAllStudents() {
        return new ArrayList<>(studentsById.values());
    }

    private String requireNonBlank(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new ValidationException(fieldName + " must not be blank.");
        }
        return value.trim();
    }

    private String normalizeAndValidateEmail(String email) {
        String cleanEmail = requireNonBlank(email, "Email").toLowerCase();
        if (!EMAIL_PATTERN.matcher(cleanEmail).matches()) {
            throw new ValidationException("Invalid email format: " + email);
        }
        return cleanEmail;
    }

    private void validatePassword(String password) {
        if (password == null || password.isBlank()) {
            throw new ValidationException("Password must not be blank.");
        }
        if (password.length() < MIN_PASSWORD_LENGTH) {
            throw new ValidationException("Password must be at least " + MIN_PASSWORD_LENGTH + " characters long.");
        }
    }
}
