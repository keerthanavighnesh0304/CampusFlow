package com.campusflow.service;

import com.campusflow.dao.EventDAO;
import com.campusflow.exception.ResourceNotFoundException;
import com.campusflow.exception.ValidationException;
import com.campusflow.model.Event;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Manages campus event creation, updates, listing, and keyword search backed by {@link EventDAO}.
 */
public class EventService {

    private final EventDAO eventDAO;
    private final AdminService adminService;

    public EventService() {
        this(new EventDAO(), null);
    }

    public EventService(AdminService adminService) {
        this(new EventDAO(), adminService);
    }

    public EventService(EventDAO eventDAO, AdminService adminService) {
        this.eventDAO = eventDAO;
        this.adminService = adminService;
    }

    /**
     * Creates and persists a new campus event after validating its metadata and capacity.
     */
    public Event createEvent(String title, String description, String venue,
                             LocalDateTime eventDate, int capacity, int adminId) {
        String cleanTitle = requireNonBlank(title, "Event title");
        String cleanDescription = description == null ? "" : description.trim();
        String cleanVenue = requireNonBlank(venue, "Event venue");
        validateEventDate(eventDate);
        validateCapacity(capacity);
        validateAdminId(adminId);

        Event event = new Event(
                cleanTitle,
                cleanDescription,
                cleanVenue,
                eventDate,
                capacity,
                adminId
        );
        return eventDAO.save(event);
    }

    /**
     * Updates an existing event without an active registration count constraint.
     */
    public Event updateEvent(int eventId, String title, String description, String venue,
                             LocalDateTime eventDate, int capacity) {
        return updateEvent(eventId, title, description, venue, eventDate, capacity, 0);
    }

    /**
     * Updates an existing event, ensuring new capacity does not drop below confirmed registrations.
     */
    public Event updateEvent(int eventId, String title, String description, String venue,
                             LocalDateTime eventDate, int capacity, int currentConfirmedCount) {
        Event existing = getEventById(eventId);
        String cleanTitle = requireNonBlank(title, "Event title");
        String cleanDescription = description == null ? "" : description.trim();
        String cleanVenue = requireNonBlank(venue, "Event venue");
        validateEventDate(eventDate);
        validateCapacity(capacity);

        if (capacity < currentConfirmedCount) {
            throw new ValidationException(
                    "Capacity (" + capacity + ") cannot be less than confirmed registrations (" + currentConfirmedCount + ").");
        }

        existing.setTitle(cleanTitle);
        existing.setDescription(cleanDescription);
        existing.setVenue(cleanVenue);
        existing.setEventDate(eventDate);
        existing.setCapacity(capacity);
        return eventDAO.update(existing);
    }

    /**
     * Finds an event by ID or throws ResourceNotFoundException if absent.
     */
    public Event getEventById(int eventId) {
        if (eventId <= 0) {
            throw new ResourceNotFoundException("Event ID must be positive: " + eventId);
        }
        return eventDAO.findById(eventId)
                .orElseThrow(() -> new ResourceNotFoundException("Event not found with ID: " + eventId));
    }

    /**
     * Returns all events ordered chronologically by event date and then ID.
     */
    public List<Event> getAllEvents() {
        return eventDAO.findAll();
    }

    /**
     * Searches events case-insensitively across title, description, and venue.
     */
    public List<Event> searchEvents(String keyword) {
        if (keyword == null || keyword.isBlank()) {
            return eventDAO.findAll();
        }
        return eventDAO.search(keyword);
    }

    private String requireNonBlank(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new ValidationException(fieldName + " must not be blank.");
        }
        return value.trim();
    }

    private void validateEventDate(LocalDateTime eventDate) {
        if (eventDate == null) {
            throw new ValidationException("Event date and time must not be null.");
        }
        if (eventDate.isBefore(LocalDateTime.now())) {
            throw new ValidationException("Event date and time must be in the future.");
        }
    }

    private void validateCapacity(int capacity) {
        if (capacity <= 0) {
            throw new ValidationException("Event capacity must be greater than zero.");
        }
    }

    private void validateAdminId(int adminId) {
        if (adminId <= 0) {
            throw new ValidationException("Creator admin ID must be positive.");
        }
        if (adminService != null) {
            adminService.getAdminById(adminId);
        }
    }
}
