package com.campusflow.service;

import com.campusflow.exception.AuthenticationException;
import com.campusflow.exception.ResourceNotFoundException;
import com.campusflow.exception.ValidationException;
import com.campusflow.model.Student;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StudentServiceTest {

    private StudentService studentService;

    @BeforeEach
    void setUp() {
        studentService = new StudentService(new InMemoryTestDaos.InMemoryStudentDAO());
    }

    @Test
    void registersAndAuthenticatesStudentSuccessfully() {
        Student created = studentService.registerStudent(
                "Aarav Patel",
                "Aarav@Campus.edu",
                "secret123",
                "Computer Science"
        );

        assertTrue(created.getId() > 0);
        assertEquals("aarav@campus.edu", created.getEmail());
        assertNotEquals("secret123", created.getPasswordHash());
        assertTrue(created.getPasswordHash().startsWith("pbkdf2$"));

        Student loggedIn = studentService.login("aarav@campus.edu", "secret123");
        assertEquals(created.getId(), loggedIn.getId());
    }

    @Test
    void rejectsDuplicateStudentEmail() {
        studentService.registerStudent("Aarav Patel", "aarav@campus.edu", "secret123", "CS");

        assertThrows(ValidationException.class, () ->
                studentService.registerStudent("Another Name", "AARAV@campus.edu", "password99", "IT"));
    }

    @Test
    void rejectsInvalidRegistrationInputs() {
        assertThrows(ValidationException.class, () ->
                studentService.registerStudent(" ", "a@b.com", "secret123", "CS"));
        assertThrows(ValidationException.class, () ->
                studentService.registerStudent("Name", "not-an-email", "secret123", "CS"));
        assertThrows(ValidationException.class, () ->
                studentService.registerStudent("Name", "a@b.com", "123", "CS"));
    }

    @Test
    void rejectsInvalidLoginCredentials() {
        studentService.registerStudent("Aarav Patel", "aarav@campus.edu", "secret123", "CS");

        assertThrows(AuthenticationException.class, () ->
                studentService.login("aarav@campus.edu", "wrongpass"));
        assertThrows(AuthenticationException.class, () ->
                studentService.login("unknown@campus.edu", "secret123"));
    }

    @Test
    void throwsWhenStudentIdNotFound() {
        assertThrows(ResourceNotFoundException.class, () -> studentService.getStudentById(999));
        assertThrows(ResourceNotFoundException.class, () -> studentService.getStudentById(0));
    }
}
