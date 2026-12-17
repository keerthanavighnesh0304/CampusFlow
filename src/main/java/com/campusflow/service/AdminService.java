package com.campusflow.service;

import com.campusflow.dao.AdminDAO;
import com.campusflow.exception.AuthenticationException;
import com.campusflow.exception.ResourceNotFoundException;
import com.campusflow.exception.ValidationException;
import com.campusflow.model.Admin;
import com.campusflow.util.PasswordUtil;

/**
 * Handles administrator authentication, provisioning, and lookup backed by {@link AdminDAO}.
 */
public class AdminService {

    private static final String ENV_INIT_ADMIN_PASSWORD = "CAMPUSFLOW_INIT_ADMIN_PASSWORD";

    private final AdminDAO adminDAO;

    public AdminService() {
        this(new AdminDAO());
    }

    public AdminService(AdminDAO adminDAO) {
        this.adminDAO = adminDAO;
    }

    /**
     * Creates an initial administrator row in MySQL if the admins table is currently empty.
     */
    public void ensureDefaultAdminExists() {
        if (adminDAO.count() == 0) {
            String initialPassword = System.getenv(ENV_INIT_ADMIN_PASSWORD);
            if (initialPassword == null || initialPassword.isBlank()) {
                initialPassword = "admin123";
            }
            registerAdmin("admin", "System Administrator", "admin@campusflow.edu", initialPassword);
        }
    }

    /**
     * Registers and persists an administrator account.
     */
    public Admin registerAdmin(String username, String name, String email, String password) {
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
        if (adminDAO.findByUsername(normalizedUsername).isPresent()) {
            throw new ValidationException("Admin username already exists: " + normalizedUsername);
        }

        Admin admin = new Admin(
                normalizedUsername,
                name.trim(),
                email.trim().toLowerCase(),
                PasswordUtil.hash(password)
        );
        return adminDAO.save(admin);
    }

    /**
     * Authenticates an administrator by username and raw password.
     */
    public Admin login(String username, String password) {
        if (username == null || username.isBlank() || password == null || password.isBlank()) {
            throw new AuthenticationException("Username and password are required.");
        }

        String normalizedUsername = username.trim().toLowerCase();
        Admin admin = adminDAO.findByUsername(normalizedUsername)
                .orElseThrow(() -> new AuthenticationException("Invalid admin username or password."));

        if (!PasswordUtil.verify(password, admin.getPasswordHash())) {
            throw new AuthenticationException("Invalid admin username or password.");
        }
        return admin;
    }

    /**
     * Finds an administrator by ID or throws ResourceNotFoundException if absent.
     */
    public Admin getAdminById(int adminId) {
        if (adminId <= 0) {
            throw new ResourceNotFoundException("Admin ID must be positive: " + adminId);
        }
        return adminDAO.findById(adminId)
                .orElseThrow(() -> new ResourceNotFoundException("Admin not found with ID: " + adminId));
    }
}
