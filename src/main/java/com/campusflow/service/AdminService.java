package com.campusflow.service;

import com.campusflow.exception.AuthenticationException;
import com.campusflow.exception.ResourceNotFoundException;
import com.campusflow.exception.ValidationException;
import com.campusflow.model.Admin;
import com.campusflow.util.PasswordUtil;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

/**
 * Handles administrator authentication and lookup using in-memory collections.
 */
public class AdminService {

    private final Map<Integer, Admin> adminsById = new HashMap<>();
    private final Map<String, Admin> adminsByUsername = new HashMap<>();
    private int nextId = 1;

    /**
     * Initializes the service with a default administrator account for console access.
     */
    public AdminService() {
        registerAdmin("admin", "System Administrator", "admin@campusflow.edu", "admin123");
    }

    /**
     * Registers an administrator account in memory.
     */
    public final Admin registerAdmin(String username, String name, String email, String password) {
        if (username == null || username.isBlank()) {
            throw new ValidationException("Admin username must not be blank.");
        }
        if (name == null || name.isBlank()) {
            throw new ValidationException("Admin name must not be blank.");
        }
        if (email == null || email.isBlank()) {
            throw new ValidationException("Admin email must not be blank.");
        }
        if (password == null || password.length() < 6) {
            throw new ValidationException("Admin password must be at least 6 characters long.");
        }

        String normalizedUsername = username.trim().toLowerCase();
        if (adminsByUsername.containsKey(normalizedUsername)) {
            throw new ValidationException("Admin username already exists: " + normalizedUsername);
        }

        Admin admin = new Admin(
                nextId++,
                normalizedUsername,
                name.trim(),
                email.trim().toLowerCase(),
                PasswordUtil.hash(password),
                LocalDateTime.now()
        );
        adminsById.put(admin.getId(), admin);
        adminsByUsername.put(normalizedUsername, admin);
        return admin;
    }

    /**
     * Authenticates an administrator by username and raw password.
     */
    public Admin login(String username, String password) {
        if (username == null || username.isBlank() || password == null || password.isBlank()) {
            throw new AuthenticationException("Username and password are required.");
        }

        String normalizedUsername = username.trim().toLowerCase();
        Admin admin = adminsByUsername.get(normalizedUsername);
        if (admin == null || !PasswordUtil.verify(password, admin.getPasswordHash())) {
            throw new AuthenticationException("Invalid admin username or password.");
        }
        return admin;
    }

    /**
     * Finds an administrator by ID or throws ResourceNotFoundException if absent.
     */
    public Admin getAdminById(int adminId) {
        Admin admin = adminsById.get(adminId);
        if (admin == null) {
            throw new ResourceNotFoundException("Admin not found with ID: " + adminId);
        }
        return admin;
    }
}
