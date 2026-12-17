package com.campusflow.ui.model;

import com.campusflow.model.Event;
import com.campusflow.model.Registration;
import com.campusflow.ui.util.UiTheme;

import javax.swing.table.AbstractTableModel;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Swing {@link AbstractTableModel} for displaying a student's {@link Registration} records
 * enriched with pre-fetched {@link Event} metadata. Must be updated on the EDT.
 */
public class RegistrationTableModel extends AbstractTableModel {

    private static final String[] COLUMNS = {
            "Reg ID", "Event ID", "Event Title", "Venue", "Event Date", "Status", "Registered At"
    };

    private List<Registration> registrations = Collections.emptyList();
    private Map<Integer, Event> eventsById = Collections.emptyMap();

    public RegistrationTableModel() {
    }

    public RegistrationTableModel(List<Registration> registrations, Map<Integer, Event> eventsById) {
        updateInternalState(registrations, eventsById);
    }

    /**
     * Replaces the displayed registration rows and event lookup map and notifies attached tables.
     * Callers must invoke this method on the Swing Event Dispatch Thread (EDT).
     */
    public void setData(List<Registration> registrations, Map<Integer, Event> eventsById) {
        updateInternalState(registrations, eventsById);
        fireTableDataChanged();
    }

    /**
     * Returns the {@link Registration} at the given model row index, or {@code null} if out of bounds.
     */
    public Registration getRegistrationAt(int rowIndex) {
        if (rowIndex < 0 || rowIndex >= registrations.size()) {
            return null;
        }
        return registrations.get(rowIndex);
    }

    @Override
    public int getRowCount() {
        return registrations.size();
    }

    @Override
    public int getColumnCount() {
        return COLUMNS.length;
    }

    @Override
    public String getColumnName(int column) {
        return COLUMNS[column];
    }

    @Override
    public Class<?> getColumnClass(int columnIndex) {
        return switch (columnIndex) {
            case 0, 1 -> Integer.class;
            default -> String.class;
        };
    }

    @Override
    public Object getValueAt(int rowIndex, int columnIndex) {
        Registration registration = getRegistrationAt(rowIndex);
        if (registration == null) {
            return null;
        }
        Event event = eventsById.get(registration.getEventId());

        return switch (columnIndex) {
            case 0 -> registration.getId();
            case 1 -> registration.getEventId();
            case 2 -> event != null ? safeText(event.getTitle()) : "Event #" + registration.getEventId();
            case 3 -> event != null ? safeText(event.getVenue()) : "";
            case 4 -> (event != null && event.getEventDate() != null)
                    ? event.getEventDate().format(UiTheme.DATE_TIME_FORMAT)
                    : "";
            case 5 -> registration.getStatus() != null ? registration.getStatus().name() : "";
            case 6 -> registration.getRegisteredAt() != null
                    ? registration.getRegisteredAt().format(UiTheme.DATE_TIME_FORMAT)
                    : "";
            default -> null;
        };
    }

    private void updateInternalState(List<Registration> newRegistrations, Map<Integer, Event> newEventsById) {
        if (newRegistrations == null || newRegistrations.isEmpty()) {
            this.registrations = Collections.emptyList();
        } else {
            List<Registration> filtered = new ArrayList<>(newRegistrations.size());
            for (Registration registration : newRegistrations) {
                if (registration != null) {
                    filtered.add(registration);
                }
            }
            this.registrations = Collections.unmodifiableList(filtered);
        }

        if (newEventsById == null || newEventsById.isEmpty()) {
            this.eventsById = Collections.emptyMap();
        } else {
            this.eventsById = Collections.unmodifiableMap(new HashMap<>(newEventsById));
        }
    }

    private static String safeText(String value) {
        return value != null ? value : "";
    }
}
