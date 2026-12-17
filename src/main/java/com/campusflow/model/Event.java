package com.campusflow.model;

import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Represents a campus event with a venue, schedule, and maximum participant capacity.
 */
public class Event {
    private int id;
    private String title;
    private String description;
    private String venue;
    private LocalDateTime eventDate;
    private int capacity;
    private int createdByAdminId;
    private LocalDateTime createdAt;

    public Event() {
    }

    public Event(String title, String description, String venue,
                 LocalDateTime eventDate, int capacity, int createdByAdminId) {
        this.title = title;
        this.description = description;
        this.venue = venue;
        this.eventDate = eventDate;
        this.capacity = capacity;
        this.createdByAdminId = createdByAdminId;
    }

    public Event(int id, String title, String description, String venue,
                 LocalDateTime eventDate, int capacity, int createdByAdminId, LocalDateTime createdAt) {
        this.id = id;
        this.title = title;
        this.description = description;
        this.venue = venue;
        this.eventDate = eventDate;
        this.capacity = capacity;
        this.createdByAdminId = createdByAdminId;
        this.createdAt = createdAt;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getVenue() {
        return venue;
    }

    public void setVenue(String venue) {
        this.venue = venue;
    }

    public LocalDateTime getEventDate() {
        return eventDate;
    }

    public void setEventDate(LocalDateTime eventDate) {
        this.eventDate = eventDate;
    }

    public int getCapacity() {
        return capacity;
    }

    public void setCapacity(int capacity) {
        this.capacity = capacity;
    }

    public int getCreatedByAdminId() {
        return createdByAdminId;
    }

    public void setCreatedByAdminId(int createdByAdminId) {
        this.createdByAdminId = createdByAdminId;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Event event)) {
            return false;
        }
        return id == event.id && Objects.equals(title, event.title);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, title);
    }

    @Override
    public String toString() {
        return "Event{" +
                "id=" + id +
                ", title='" + title + '\'' +
                ", venue='" + venue + '\'' +
                ", eventDate=" + eventDate +
                ", capacity=" + capacity +
                ", createdByAdminId=" + createdByAdminId +
                '}';
    }
}
