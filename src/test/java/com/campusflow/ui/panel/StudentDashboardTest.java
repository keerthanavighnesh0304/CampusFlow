package com.campusflow.ui.panel;

import com.campusflow.model.Event;
import com.campusflow.model.Registration;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class StudentDashboardTest {

    @Test
    void computesRealOverviewStatsFromEventsAndRegistrations() {
        LocalDateTime now = LocalDateTime.of(2026, 12, 17, 12, 0);
        List<Event> events = List.of(
                new Event(1, "Past Event", "Done", "Hall A", now.minusDays(1), 40, 1, null),
                new Event(2, "Upcoming 1", "Next", "Hall B", now.plusDays(2), 50, 1, null),
                new Event(3, "Upcoming 2", "Later", "Hall C", now.plusDays(5), 60, 1, null)
        );
        List<Registration> registrations = List.of(
                new Registration(10, 1, 2, Registration.Status.CONFIRMED, now.minusHours(3)),
                new Registration(11, 1, 3, Registration.Status.CANCELLED, now.minusHours(2)),
                new Registration(12, 1, 1, Registration.Status.CONFIRMED, now.minusDays(2))
        );

        StudentDashboardPanel.OverviewStats stats =
                StudentDashboardPanel.computeOverviewStats(events, registrations, now);

        assertEquals(3, stats.totalEvents());
        assertEquals(2, stats.confirmedCount());
        assertEquals(1, stats.cancelledCount());
        assertEquals(2, stats.upcomingCount());
    }

    @Test
    void computesZeroStatsForEmptyOrNullLists() {
        StudentDashboardPanel.OverviewStats stats =
                StudentDashboardPanel.computeOverviewStats(null, List.of(), LocalDateTime.now());

        assertEquals(0, stats.totalEvents());
        assertEquals(0, stats.confirmedCount());
        assertEquals(0, stats.cancelledCount());
        assertEquals(0, stats.upcomingCount());
    }
}
