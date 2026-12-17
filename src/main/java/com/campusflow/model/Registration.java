package com.campusflow.model;

import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Represents a student's registration record for a campus event.
 */
public class Registration {

    /**
     * Lifecycle status of an event registration.
     */
    public enum Status {
        CONFIRMED,
        CANCELLED
    }

    private int id;
    private int studentId;
    private int eventId;
    private Status status;
    private LocalDateTime registeredAt;

    public Registration() {
    }

    public Registration(int studentId, int eventId, Status status) {
        this.studentId = studentId;
        this.eventId = eventId;
        this.status = status;
    }

    public Registration(int id, int studentId, int eventId, Status status, LocalDateTime registeredAt) {
        this.id = id;
        this.studentId = studentId;
        this.eventId = eventId;
        this.status = status;
        this.registeredAt = registeredAt;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public int getStudentId() {
        return studentId;
    }

    public void setStudentId(int studentId) {
        this.studentId = studentId;
    }

    public int getEventId() {
        return eventId;
    }

    public void setEventId(int eventId) {
        this.eventId = eventId;
    }

    public Status getStatus() {
        return status;
    }

    public void setStatus(Status status) {
        this.status = status;
    }

    public LocalDateTime getRegisteredAt() {
        return registeredAt;
    }

    public void setRegisteredAt(LocalDateTime registeredAt) {
        this.registeredAt = registeredAt;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Registration that)) {
            return false;
        }
        return id == that.id
                && studentId == that.studentId
                && eventId == that.eventId;
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, studentId, eventId);
    }

    @Override
    public String toString() {
        return "Registration{" +
                "id=" + id +
                ", studentId=" + studentId +
                ", eventId=" + eventId +
                ", status=" + status +
                ", registeredAt=" + registeredAt +
                '}';
    }
}
