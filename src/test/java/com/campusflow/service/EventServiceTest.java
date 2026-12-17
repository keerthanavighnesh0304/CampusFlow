package com.campusflow.service;

import com.campusflow.exception.ResourceNotFoundException;
import com.campusflow.exception.ValidationException;
import com.campusflow.model.Event;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class EventServiceTest {

    private EventService eventService;
    private LocalDateTime futureDate;

    @BeforeEach
    void setUp() {
        AdminService adminService = new AdminService(new InMemoryTestDaos.InMemoryAdminDAO());
        adminService.ensureDefaultAdminExists();
        eventService = new EventService(new InMemoryTestDaos.InMemoryEventDAO(), adminService);
        futureDate = LocalDateTime.now().plusDays(10).withNano(0);
    }

    @Test
    void createsUpdatesAndSearchesEvents() {
        Event hackathon = eventService.createEvent(
                "Spring Hackathon",
                "Build campus tools in 24 hours",
                "Innovation Hub",
                futureDate,
                50,
                1
        );

        Event workshop = eventService.createEvent(
                "Cloud Workshop",
                "Intro to containers",
                "Lab 204",
                futureDate.plusDays(2),
                30,
                1
        );

        assertEquals(2, eventService.getAllEvents().size());

        List<Event> searchByTitle = eventService.searchEvents("hackathon");
        assertEquals(1, searchByTitle.size());
        assertEquals(hackathon.getId(), searchByTitle.get(0).getId());

        List<Event> searchByVenue = eventService.searchEvents("lab 204");
        assertEquals(1, searchByVenue.size());
        assertEquals(workshop.getId(), searchByVenue.get(0).getId());

        Event updated = eventService.updateEvent(
                hackathon.getId(),
                "Spring Hackathon 2.0",
                "Updated description",
                "Main Auditorium",
                futureDate.plusDays(1),
                80,
                10
        );
        assertEquals("Spring Hackathon 2.0", updated.getTitle());
        assertEquals(80, updated.getCapacity());
    }

    @Test
    void rejectsInvalidEventParametersAndMissingIds() {
        assertThrows(ValidationException.class, () ->
                eventService.createEvent("", "Desc", "Hall", futureDate, 20, 1));
        assertThrows(ValidationException.class, () ->
                eventService.createEvent("Title", "Desc", "Hall", futureDate, 0, 1));
        assertThrows(ValidationException.class, () ->
                eventService.createEvent("Title", "Desc", "Hall", LocalDateTime.now().minusDays(1), 20, 1));
        assertThrows(ResourceNotFoundException.class, () ->
                eventService.getEventById(404));
    }

    @Test
    void preventsShrinkingCapacityBelowConfirmedRegistrations() {
        Event event = eventService.createEvent("AI Seminar", "Talk", "Room 101", futureDate, 25, 1);

        assertThrows(ValidationException.class, () ->
                eventService.updateEvent(event.getId(), "AI Seminar", "Talk", "Room 101", futureDate, 5, 10));
    }
}
