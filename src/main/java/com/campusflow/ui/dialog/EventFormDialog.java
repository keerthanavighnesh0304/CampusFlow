package com.campusflow.ui.dialog;

import com.campusflow.app.AppContext;
import com.campusflow.model.Event;
import com.campusflow.ui.component.VectorIcon;
import com.campusflow.ui.util.SwingAsync;
import com.campusflow.ui.util.UiTheme;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.Window;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;

/**
 * Modal dialog for creating a new campus event or updating an existing one asynchronously
 * via {@link SwingAsync} and {@link com.campusflow.service.EventService}.
 */
public class EventFormDialog extends JDialog {

    private final AppContext appContext;
    private final int adminId;
    private final Event existingEvent;
    private final Runnable onSaved;

    private final JTextField titleField = new JTextField(26);
    private final JTextArea descriptionArea = new JTextArea(4, 26);
    private final JTextField venueField = new JTextField(26);
    private final JTextField dateTimeField = new JTextField(26);
    private final JTextField capacityField = new JTextField(26);

    private final JButton saveButton;
    private final JButton cancelButton = UiTheme.createOutlineButton("Cancel");

    public EventFormDialog(Window owner,
                           AppContext appContext,
                           int adminId,
                           Event existingEvent,
                           Runnable onSaved) {
        super(owner, existingEvent == null ? "Create Campus Event" : "Update Campus Event", ModalityType.APPLICATION_MODAL);
        this.appContext = appContext;
        this.adminId = adminId;
        this.existingEvent = existingEvent;
        this.onSaved = onSaved;
        this.saveButton = UiTheme.createPrimaryButton(existingEvent == null ? "Create Event" : "Save Changes");
        this.saveButton.setIcon(VectorIcon.white(
                existingEvent == null ? VectorIcon.Kind.PLUS : VectorIcon.Kind.EDIT, 14));
        this.saveButton.setIconTextGap(6);

        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        buildLayout();
        populateIfEditing();
        wireActions();

        pack();
        setMinimumSize(new Dimension(500, 520));
        setLocationRelativeTo(owner);
        UiTheme.applyTheme(this);
    }

    private void buildLayout() {
        setLayout(new BorderLayout(0, 14));
        if (getContentPane() instanceof JPanel content) {
            UiTheme.markRole(content, UiTheme.ROLE_MAIN_BG);
            content.setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));
        }

        JPanel headerBanner = UiTheme.createAccentBannerPanel(12);
        headerBanner.setLayout(new GridLayout(2, 1, 0, 2));
        JLabel title = new JLabel(existingEvent == null ? "Create New Campus Event" : "Update Event Details");
        title.setFont(UiTheme.FONT_SUBTITLE);
        UiTheme.markRole(title, UiTheme.ROLE_TEXT_PRIMARY);
        JLabel subtitle = new JLabel(existingEvent == null
                ? "Publish a new event with venue, schedule, and maximum seat capacity."
                : "Editing Event #" + existingEvent.getId() + " — capacity cannot be reduced below active bookings.");
        subtitle.setFont(UiTheme.FONT_SMALL);
        UiTheme.markRole(subtitle, UiTheme.ROLE_TEXT_SECONDARY);
        headerBanner.add(title);
        headerBanner.add(subtitle);

        JPanel formCard = UiTheme.createCardPanel(18);
        formCard.setLayout(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1.0;

        addTextRow(formCard, gbc, 0, "Event Title", titleField);

        gbc.gridx = 0;
        gbc.gridy = 2;
        gbc.insets = new Insets(10, 0, 4, 0);
        JLabel descLabel = new JLabel("Description");
        descLabel.setFont(UiTheme.FONT_BODY_BOLD);
        UiTheme.markRole(descLabel, UiTheme.ROLE_TEXT_PRIMARY);
        formCard.add(descLabel, gbc);

        gbc.gridy = 3;
        gbc.insets = new Insets(0, 0, 0, 0);
        descriptionArea.setLineWrap(true);
        descriptionArea.setWrapStyleWord(true);
        UiTheme.styleTextInput(descriptionArea);
        JScrollPane descScroll = new JScrollPane(descriptionArea);
        UiTheme.styleScrollPane(descScroll);
        descScroll.setPreferredSize(new Dimension(0, 86));
        formCard.add(descScroll, gbc);

        addTextRow(formCard, gbc, 2, "Venue", venueField);
        addTextRow(formCard, gbc, 3, "Date & Time (yyyy-MM-dd HH:mm)", dateTimeField);
        addTextRow(formCard, gbc, 4, "Capacity", capacityField);

        JPanel buttonRow = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        buttonRow.setOpaque(false);
        buttonRow.add(cancelButton);
        buttonRow.add(saveButton);

        add(headerBanner, BorderLayout.NORTH);
        add(formCard, BorderLayout.CENTER);
        add(buttonRow, BorderLayout.SOUTH);
    }

    private void populateIfEditing() {
        if (existingEvent == null) {
            return;
        }
        titleField.setText(existingEvent.getTitle());
        descriptionArea.setText(existingEvent.getDescription() != null ? existingEvent.getDescription() : "");
        venueField.setText(existingEvent.getVenue());
        if (existingEvent.getEventDate() != null) {
            dateTimeField.setText(existingEvent.getEventDate().format(UiTheme.DATE_TIME_FORMAT));
        }
        capacityField.setText(String.valueOf(existingEvent.getCapacity()));
    }

    private void wireActions() {
        cancelButton.addActionListener(e -> dispose());
        saveButton.addActionListener(e -> handleSave());
    }

    private void handleSave() {
        String title = titleField.getText();
        String description = descriptionArea.getText();
        String venue = venueField.getText();

        final LocalDateTime eventDate;
        try {
            eventDate = LocalDateTime.parse(dateTimeField.getText().trim(), UiTheme.DATE_TIME_FORMAT);
        } catch (DateTimeParseException ex) {
            SwingAsync.showError(this, "Invalid Date/Time",
                    "Please enter a valid date and time in format yyyy-MM-dd HH:mm (e.g. 2027-02-15 14:30).");
            return;
        }

        final int capacity;
        try {
            capacity = Integer.parseInt(capacityField.getText().trim());
        } catch (NumberFormatException ex) {
            SwingAsync.showError(this, "Invalid Capacity", "Capacity must be a whole number.");
            return;
        }

        SwingAsync.run(
                this,
                () -> {
                    if (existingEvent == null) {
                        return appContext.getEventService().createEvent(
                                title, description, venue, eventDate, capacity, adminId);
                    }
                    int confirmedCount = appContext.getRegistrationService().getConfirmedCount(existingEvent.getId());
                    return appContext.getEventService().updateEvent(
                            existingEvent.getId(), title, description, venue, eventDate, capacity, confirmedCount);
                },
                savedEvent -> {
                    String action = existingEvent == null ? "created" : "updated";
                    SwingAsync.showInfo(this, "Event Saved",
                            "Event '" + savedEvent.getTitle() + "' (ID #" + savedEvent.getId() + ") " + action + ".");
                    if (onSaved != null) {
                        onSaved.run();
                    }
                    dispose();
                },
                error -> SwingAsync.showError(this, "Could Not Save Event", SwingAsync.formatErrorMessage(error)),
                null,
                saveButton, cancelButton, titleField, descriptionArea, venueField, dateTimeField, capacityField
        );
    }

    private static void addTextRow(JPanel panel, GridBagConstraints gbc, int rowIndex,
                                   String labelText, JTextField field) {
        gbc.gridx = 0;
        gbc.gridy = rowIndex * 2;
        gbc.insets = new Insets(rowIndex == 0 ? 0 : 10, 0, 4, 0);
        JLabel label = new JLabel(labelText);
        label.setFont(UiTheme.FONT_BODY_BOLD);
        UiTheme.markRole(label, UiTheme.ROLE_TEXT_PRIMARY);
        panel.add(label, gbc);

        gbc.gridy = rowIndex * 2 + 1;
        gbc.insets = new Insets(0, 0, 0, 0);
        UiTheme.styleTextInput(field);
        field.setPreferredSize(new Dimension(0, 38));
        panel.add(field, gbc);
    }
}
