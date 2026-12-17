package com.campusflow.ui.panel;

import com.campusflow.model.Event;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;

class AdminDashboardTest {

    @Test
    void computesRealAdminOverviewStats() {
        LocalDateTime future = LocalDateTime.of(2027, 2, 1, 10, 0);
        Event e1 = new Event(1, "Hackathon", "24h", "Auditorium", future, 50, 1, null);
        Event e2 = new Event(2, "AI Workshop", "Hands-on", "Lab 1", future.plusDays(1), 20, 1, null);

        AdminDashboardPanel.AdminOverviewStats stats = AdminDashboardPanel.computeOverviewStats(
                List.of(e1, e2),
                Map.of(1, 12, 2, 5),
                Optional.of(e1)
        );

        assertEquals(2, stats.totalEvents());
        assertEquals(17, stats.totalConfirmedRegistrations());
        assertEquals(53, stats.totalAvailableSeats());
        assertEquals("Hackathon", stats.mostPopularTitle());
    }

    @Test
    void handlesEmptyEventsAndNoPopularEvent() {
        AdminDashboardPanel.AdminOverviewStats stats = AdminDashboardPanel.computeOverviewStats(
                null,
                null,
                Optional.empty()
        );

        assertEquals(0, stats.totalEvents());
        assertEquals(0, stats.totalConfirmedRegistrations());
        assertEquals(0, stats.totalAvailableSeats());
        assertEquals("None yet", stats.mostPopularTitle());
    }
}
