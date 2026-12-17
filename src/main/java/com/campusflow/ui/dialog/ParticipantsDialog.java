package com.campusflow.ui.dialog;

import com.campusflow.app.AppContext;
import com.campusflow.model.Event;
import com.campusflow.model.Student;
import com.campusflow.ui.component.CapacityBar;
import com.campusflow.ui.model.ParticipantTableModel;
import com.campusflow.ui.util.SwingAsync;
import com.campusflow.ui.util.UiTheme;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.table.TableColumnModel;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.awt.Window;
import java.util.List;

/**
 * Modal dialog displaying confirmed student participants for a specific {@link Event}
 * backed by {@link ParticipantTableModel}, capacity indicator, and asynchronous {@link SwingAsync} loading.
 */
public class ParticipantsDialog extends JDialog {

    private final AppContext appContext;
    private final Event event;

    private final ParticipantTableModel tableModel = new ParticipantTableModel();
    private final JTable participantsTable = new JTable(tableModel);
    private final JLabel countLabel = new JLabel("Loading participants...");
    private final CapacityBar capacityBar = new CapacityBar();
    private final JButton refreshButton = UiTheme.createOutlineButton("Refresh");
    private final JButton closeButton = UiTheme.createPrimaryButton("Close");

    public ParticipantsDialog(Window owner, AppContext appContext, Event event) {
        super(owner, "Registered Participants - " + event.getTitle(), ModalityType.APPLICATION_MODAL);
        this.appContext = appContext;
        this.event = event;

        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        buildLayout();
        wireActions();

        setSize(new Dimension(760, 470));
        setMinimumSize(new Dimension(620, 360));
        setLocationRelativeTo(owner);
        UiTheme.applyTheme(this);
        loadParticipants();
    }

    public ParticipantTableModel getTableModel() {
        return tableModel;
    }

    /**
     * Loads registered participants off the EDT and updates the table on the EDT.
     */
    public void loadParticipants() {
        SwingAsync.run(
                this,
                () -> appContext.getRegistrationService().getRegisteredParticipants(event.getId()),
                this::applyParticipants,
                error -> {
                    countLabel.setText("Failed to load participants.");
                    SwingAsync.showError(this, "Error Loading Participants", SwingAsync.formatErrorMessage(error));
                },
                null,
                refreshButton
        );
    }

    private void applyParticipants(List<Student> participants) {
        tableModel.setData(participants);
        countLabel.setText("Confirmed Participants: " + participants.size() + " / " + event.getCapacity());
        capacityBar.setProgress(participants.size(), event.getCapacity());
    }

    private void buildLayout() {
        setLayout(new BorderLayout(0, 12));
        if (getContentPane() instanceof JPanel content) {
            UiTheme.markRole(content, UiTheme.ROLE_MAIN_BG);
            content.setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));
        }

        JPanel headerCard = UiTheme.createAccentBannerPanel(14);
        headerCard.setLayout(new BorderLayout(0, 10));

        JPanel info = new JPanel(new GridLayout(2, 1, 0, 3));
        info.setOpaque(false);

        JLabel titleLabel = new JLabel(event.getTitle() + "  (Event #" + event.getId() + ")");
        titleLabel.setFont(UiTheme.FONT_SUBTITLE);
        UiTheme.markRole(titleLabel, UiTheme.ROLE_TEXT_PRIMARY);

        String dateText = event.getEventDate() != null
                ? event.getEventDate().format(UiTheme.DATE_TIME_FORMAT)
                : "";
        JLabel metaLabel = new JLabel("Venue: " + event.getVenue() + "  ·  Date: " + dateText);
        metaLabel.setFont(UiTheme.FONT_SMALL);
        UiTheme.markRole(metaLabel, UiTheme.ROLE_TEXT_SECONDARY);

        info.add(titleLabel);
        info.add(metaLabel);

        headerCard.add(info, BorderLayout.NORTH);
        headerCard.add(capacityBar, BorderLayout.SOUTH);

        JPanel tableCard = UiTheme.createCardPanel(14);
        tableCard.setLayout(new BorderLayout(0, 10));

        countLabel.setFont(UiTheme.FONT_BODY_BOLD);
        UiTheme.markRole(countLabel, UiTheme.ROLE_TEXT_ACCENT);

        UiTheme.styleTable(participantsTable);
        participantsTable.setAutoCreateRowSorter(true);
        configureColumns(participantsTable.getColumnModel());
        JScrollPane scrollPane = new JScrollPane(participantsTable);
        UiTheme.styleScrollPane(scrollPane);

        tableCard.add(countLabel, BorderLayout.NORTH);
        tableCard.add(scrollPane, BorderLayout.CENTER);

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        footer.setOpaque(false);
        footer.add(refreshButton);
        footer.add(closeButton);

        add(headerCard, BorderLayout.NORTH);
        add(tableCard, BorderLayout.CENTER);
        add(footer, BorderLayout.SOUTH);
    }

    private void wireActions() {
        refreshButton.addActionListener(e -> loadParticipants());
        closeButton.addActionListener(e -> dispose());
    }

    private static void configureColumns(TableColumnModel columns) {
        columns.getColumn(0).setMinWidth(92);
        columns.getColumn(0).setPreferredWidth(98);
        columns.getColumn(0).setMaxWidth(115);
        columns.getColumn(1).setPreferredWidth(150);
        columns.getColumn(2).setPreferredWidth(235);
        columns.getColumn(3).setPreferredWidth(110);
        columns.getColumn(4).setPreferredWidth(135);
    }
}
