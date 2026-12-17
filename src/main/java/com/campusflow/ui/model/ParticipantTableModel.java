package com.campusflow.ui.model;

import com.campusflow.model.Student;
import com.campusflow.ui.util.UiTheme;

import javax.swing.table.AbstractTableModel;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Swing {@link AbstractTableModel} for displaying registered {@link Student} participants
 * for a campus event. Must be updated on the EDT.
 */
public class ParticipantTableModel extends AbstractTableModel {

    private static final String[] COLUMNS = {
            "Student ID", "Name", "Email", "Department", "Registered On"
    };

    private List<Student> participants = Collections.emptyList();

    public ParticipantTableModel() {
    }

    public ParticipantTableModel(List<Student> participants) {
        updateInternalState(participants);
    }

    /**
     * Replaces the displayed participant list and notifies attached tables.
     * Callers must invoke this method on the Swing Event Dispatch Thread (EDT).
     */
    public void setData(List<Student> participants) {
        updateInternalState(participants);
        fireTableDataChanged();
    }

    /**
     * Returns the {@link Student} at the given model row index, or {@code null} if out of bounds.
     */
    public Student getParticipantAt(int rowIndex) {
        if (rowIndex < 0 || rowIndex >= participants.size()) {
            return null;
        }
        return participants.get(rowIndex);
    }

    @Override
    public int getRowCount() {
        return participants.size();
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
        return columnIndex == 0 ? Integer.class : String.class;
    }

    @Override
    public Object getValueAt(int rowIndex, int columnIndex) {
        Student student = getParticipantAt(rowIndex);
        if (student == null) {
            return null;
        }
        return switch (columnIndex) {
            case 0 -> student.getId();
            case 1 -> safeText(student.getName());
            case 2 -> safeText(student.getEmail());
            case 3 -> safeText(student.getDepartment());
            case 4 -> student.getCreatedAt() != null
                    ? student.getCreatedAt().format(UiTheme.DATE_TIME_FORMAT)
                    : "";
            default -> null;
        };
    }

    private void updateInternalState(List<Student> newParticipants) {
        if (newParticipants == null || newParticipants.isEmpty()) {
            this.participants = Collections.emptyList();
        } else {
            List<Student> filtered = new ArrayList<>(newParticipants.size());
            for (Student student : newParticipants) {
                if (student != null) {
                    filtered.add(student);
                }
            }
            this.participants = Collections.unmodifiableList(filtered);
        }
    }

    private static String safeText(String value) {
        return value != null ? value : "";
    }
}
