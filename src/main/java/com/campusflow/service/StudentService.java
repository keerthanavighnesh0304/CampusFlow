package com.campusflow.service;

import com.campusflow.dao.StudentDAO;
import com.campusflow.exception.AuthenticationException;
import com.campusflow.exception.ResourceNotFoundException;
import com.campusflow.exception.ValidationException;
import com.campusflow.model.Student;
import com.campusflow.util.PasswordUtil;

import java.util.List;
import java.util.regex.Pattern;

/**
 * Handles student registration, authentication, and lookup backed by {@link StudentDAO}.
 */
public class StudentService {

    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");
    private static final int MIN_PASSWORD_LENGTH = 6;

    private final StudentDAO studentDAO;

    public StudentService() {
        this(new StudentDAO());
    }

    public StudentService(StudentDAO studentDAO) {
        this.studentDAO = studentDAO;
    }

    /**
     * Registers a new student after validating profile fields, email uniqueness, and password strength.
     */
    public Student registerStudent(String name, String email, String password, String department) {
        String cleanName = requireNonBlank(name, "Student name");
        String normalizedEmail = normalizeAndValidateEmail(email);
        validatePassword(password);
        String cleanDepartment = requireNonBlank(department, "Department");

        if (studentDAO.findByEmail(normalizedEmail).isPresent()) {
            throw new ValidationException("A student with email '" + normalizedEmail + "' is already registered.");
        }

        Student student = new Student(
                cleanName,
                normalizedEmail,
                PasswordUtil.hash(password),
                cleanDepartment
        );
        return studentDAO.save(student);
    }

    /**
     * Authenticates a student by email and raw password.
     */
    public Student login(String email, String password) {
        if (email == null || email.isBlank() || password == null || password.isBlank()) {
            throw new AuthenticationException("Email and password are required.");
        }

        String normalizedEmail = email.trim().toLowerCase();
        Student student = studentDAO.findByEmail(normalizedEmail)
                .orElseThrow(() -> new AuthenticationException("Invalid student email or password."));

        if (!PasswordUtil.verify(password, student.getPasswordHash())) {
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
        return studentDAO.findById(studentId)
                .orElseThrow(() -> new ResourceNotFoundException("Student not found with ID: " + studentId));
    }

    /**
     * Returns all registered students.
     */
    public List<Student> getAllStudents() {
        return studentDAO.findAll();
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
