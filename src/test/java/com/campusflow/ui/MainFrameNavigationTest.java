package com.campusflow.ui;

import com.campusflow.app.AppContext;
import com.campusflow.model.Admin;
import com.campusflow.model.Student;
import com.campusflow.ui.panel.AdminDashboardPanel;
import com.campusflow.ui.panel.StudentDashboardPanel;
import com.campusflow.ui.util.UiTheme;
import com.campusflow.util.DatabaseConnection;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;

import javax.swing.SwingUtilities;
import java.awt.GraphicsEnvironment;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

class MainFrameNavigationTest {

    @AfterEach
    void resetTheme() {
        UiTheme.setMode(UiTheme.Mode.NIGHT);
    }

    @Test
    void navigatesToStudentDashboardPreservesThemeAndClearsSessionOnLogout() throws Exception {
        Assumptions.assumeFalse(GraphicsEnvironment.isHeadless(), "Skipping Swing frame test in headless environment");

        AppContext context = new AppContext(new DatabaseConnection(null, null, null));
        SwingUtilities.invokeAndWait(() -> {
            UiTheme.setMode(UiTheme.Mode.NIGHT);
            MainFrame frame = new MainFrame(context);
            frame.setDialogsEnabled(false);
            try {
                assertEquals("CampusFlow", frame.getTitle());
                assertEquals(3, frame.getAuthPanel().getAuthTabs().getTabCount());
                assertNull(frame.getCurrentStudent());
                assertNull(frame.getCurrentAdmin());
                assertNull(frame.getStudentDashboardPanel());

                Student student = new Student(1, "Aarav Patel", "aarav@campus.edu", "hash", "CS", LocalDateTime.now());
                frame.onStudentAuthenticated(student);
                assertSame(student, frame.getCurrentStudent());
                assertNull(frame.getCurrentAdmin());
                assertNotNull(frame.getStudentDashboardPanel());
                assertEquals("Student: Aarav Patel (CS)", frame.getHeaderSessionText());
                assertEquals("Authenticated as student Aarav Patel.", frame.getStatusText());

                // Switch theme and dashboard section while logged in.
                frame.toggleTheme();
                assertEquals(UiTheme.Mode.MORNING, UiTheme.getMode());
                frame.getStudentDashboardPanel().switchSection(StudentDashboardPanel.SECTION_BROWSE);
                assertEquals(StudentDashboardPanel.SECTION_BROWSE,
                        frame.getStudentDashboardPanel().getCurrentSection());

                // Logout clears student session, removes dashboard, preserves Morning theme.
                frame.onLogout();
                assertNull(frame.getCurrentStudent());
                assertNull(frame.getStudentDashboardPanel());
                assertEquals("Guest View", frame.getHeaderSessionText());
                assertEquals(UiTheme.Mode.MORNING, UiTheme.getMode());

                Admin admin = new Admin(1, "admin", "System Administrator", "admin@campus.edu", "hash", LocalDateTime.now());
                frame.onAdminAuthenticated(admin);
                assertSame(admin, frame.getCurrentAdmin());
                assertNull(frame.getCurrentStudent());
                assertNull(frame.getStudentDashboardPanel());
                assertNotNull(frame.getAdminDashboardPanel());
                assertEquals("Admin: System Administrator (admin)", frame.getHeaderSessionText());

                frame.getAdminDashboardPanel().switchSection(AdminDashboardPanel.SECTION_MANAGE_EVENTS);
                assertEquals(AdminDashboardPanel.SECTION_MANAGE_EVENTS,
                        frame.getAdminDashboardPanel().getCurrentSection());
                frame.toggleTheme();
                assertEquals(UiTheme.Mode.NIGHT, UiTheme.getMode());

                frame.onLogout();
                assertNull(frame.getCurrentAdmin());
                assertNull(frame.getAdminDashboardPanel());
                assertEquals("Guest View", frame.getHeaderSessionText());
                assertEquals(UiTheme.Mode.NIGHT, UiTheme.getMode());
            } finally {
                frame.dispose();
            }
        });
    }
}
