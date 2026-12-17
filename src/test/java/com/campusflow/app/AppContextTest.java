package com.campusflow.app;

import com.campusflow.exception.DataAccessException;
import com.campusflow.ui.util.SwingAsync;
import com.campusflow.util.DatabaseConnection;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AppContextTest {

    @Test
    void wiresAllServicesWithProvidedDatabaseConnection() {
        DatabaseConnection db = new DatabaseConnection("jdbc:mysql://localhost:3306/campusflow_test", "user", "pass");
        AppContext context = new AppContext(db);

        assertSame(db, context.getDatabaseConnection());
        assertNotNull(context.getStudentService());
        assertNotNull(context.getAdminService());
        assertNotNull(context.getEventService());
        assertNotNull(context.getRegistrationService());
    }

    @Test
    void throwsDataAccessExceptionWhenDatabaseIsNotConfigured() {
        AppContext context = new AppContext(new DatabaseConnection(null, null, null));
        assertThrows(DataAccessException.class, context::initializeDatabase);
    }

    @Test
    void formatsDomainExceptionsCleanlyForSwingDialogs() {
        DataAccessException ex = new DataAccessException("Connection refused");
        assertEquals("Connection refused", SwingAsync.formatErrorMessage(ex));
        assertEquals("Unexpected error: boom", SwingAsync.formatErrorMessage(new IllegalStateException("boom")));
    }
}
