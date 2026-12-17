package com.campusflow.app;

import com.campusflow.dao.AdminDAO;
import com.campusflow.dao.EventDAO;
import com.campusflow.dao.RegistrationDAO;
import com.campusflow.dao.StudentDAO;
import com.campusflow.exception.DataAccessException;
import com.campusflow.service.AdminService;
import com.campusflow.service.EventService;
import com.campusflow.service.RegistrationService;
import com.campusflow.service.StudentService;
import com.campusflow.util.DatabaseConnection;

import java.util.Objects;

/**
 * Application composition root that wires {@link DatabaseConnection}, DAOs, and services
 * once via constructor injection so both the Swing UI and console fallback share identical
 * backend dependencies.
 */
public class AppContext {

    private final DatabaseConnection databaseConnection;
    private final StudentService studentService;
    private final AdminService adminService;
    private final EventService eventService;
    private final RegistrationService registrationService;

    /**
     * Creates an application context using default environment / {@code db.properties} settings.
     */
    public AppContext() {
        this(new DatabaseConnection());
    }

    /**
     * Creates an application context using the supplied {@link DatabaseConnection}.
     */
    public AppContext(DatabaseConnection databaseConnection) {
        this.databaseConnection = Objects.requireNonNull(databaseConnection, "databaseConnection must not be null");

        StudentDAO studentDAO = new StudentDAO(databaseConnection);
        AdminDAO adminDAO = new AdminDAO(databaseConnection);
        EventDAO eventDAO = new EventDAO(databaseConnection);
        RegistrationDAO registrationDAO = new RegistrationDAO(databaseConnection);

        this.studentService = new StudentService(studentDAO);
        this.adminService = new AdminService(adminDAO);
        this.eventService = new EventService(eventDAO, adminService);
        this.registrationService = new RegistrationService(studentService, eventService, registrationDAO);
    }

    /**
     * Verifies database configuration and connectivity, then ensures a default administrator exists.
     */
    public void initializeDatabase() {
        if (!databaseConnection.isConfigured()) {
            throw new DataAccessException(
                    "Database configuration missing. Set CAMPUSFLOW_DB_URL, CAMPUSFLOW_DB_USER, and "
                            + "CAMPUSFLOW_DB_PASSWORD, or create a local db.properties file from db.properties.example.");
        }
        if (!databaseConnection.testConnection()) {
            throw new DataAccessException(
                    "Unable to connect to MySQL at: " + databaseConnection.getUrl()
                            + ". Verify MySQL is running and the campusflow schema has been initialized.");
        }
        adminService.ensureDefaultAdminExists();
    }

    public DatabaseConnection getDatabaseConnection() {
        return databaseConnection;
    }

    public StudentService getStudentService() {
        return studentService;
    }

    public AdminService getAdminService() {
        return adminService;
    }

    public EventService getEventService() {
        return eventService;
    }

    public RegistrationService getRegistrationService() {
        return registrationService;
    }
}
