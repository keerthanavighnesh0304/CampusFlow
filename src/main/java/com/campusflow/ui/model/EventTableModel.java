package com.campusflow.ui.model;

import com.campusflow.model.Event;
import com.campusflow.ui.util.UiTheme;

import javax.swing.table.AbstractTableModel;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Swing {@link AbstractTableModel} for displaying {@link Event} rows alongside confirmed
 * registration counts and remaining available seats. Must be updated on the EDT.
 */
public class EventTableModel extends AbstractTableModel {

    private static final String[] COLUMNS = {
            "ID", "Title", "Venue", "Date & Time", "Capacity", "Registered", "Available"
    };

    private List<Event> events = Collections.emptyList();
    private Map<Integer, Integer> confirmedCounts = Collections.emptyMap();

    public EventTableModel() {
    }

    public EventTableModel(List<Event> events, Map<Integer, Integer> confirmedCounts) {
        updateInternalState(events, confirmedCounts);
    }

    /**
     * Replaces the displayed event list and confirmed counts and notifies attached tables.
     * Callers must invoke this method on the Swing Event Dispatch Thread (EDT).
     */
    public void setData(List<Event> events, Map<Integer, Integer> confirmedCounts) {
        updateInternalState(events, confirmedCounts);
        fireTableDataChanged();
    }

    /**
     * Returns the {@link Event} at the given model row index, or {@code null} if out of bounds.
     */
    public Event getEventAt(int rowIndex) {
        if (rowIndex < 0 || rowIndex >= events.size()) {
            return null;
        }
        return events.get(rowIndex);
    }

    @Override
    public int getRowCount() {
        return events.size();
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
            case 0, 4, 5, 6 -> Integer.class;
            default -> String.class;
        };
    }

    @Override
    public Object getValueAt(int rowIndex, int columnIndex) {
        Event event = getEventAt(rowIndex);
        if (event == null) {
            return null;
        }
        int confirmed = Math.max(0, confirmedCounts.getOrDefault(event.getId(), 0));
        int available = Math.max(0, event.getCapacity() - confirmed);

        return switch (columnIndex) {
            case 0 -> event.getId();
            case 1 -> safeText(event.getTitle());
            case 2 -> safeText(event.getVenue());
            case 3 -> event.getEventDate() != null ? event.getEventDate().format(UiTheme.DATE_TIME_FORMAT) : "";
            case 4 -> event.getCapacity();
            case 5 -> confirmed;
            case 6 -> available;
            default -> null;
        };
    }

    private void updateInternalState(List<Event> newEvents, Map<Integer, Integer> newCounts) {
        if (newEvents == null || newEvents.isEmpty()) {
            this.events = Collections.emptyList();
        } else {
            List<Event> filtered = new ArrayList<>(newEvents.size());
            for (Event event : newEvents) {
                if (event != null) {
                    filtered.add(event);
                }
            }
            this.events = Collections.unmodifiableList(filtered);
        }

        if (newCounts == null || newCounts.isEmpty()) {
            this.confirmedCounts = Collections.emptyMap();
        } else {
            this.confirmedCounts = Collections.unmodifiableMap(new HashMap<>(newCounts));
        }
    }

    private static String safeText(String value) {
        return value != null ? value : "";
    }
}
