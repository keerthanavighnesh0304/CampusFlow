package com.campusflow.ui.panel;

import com.campusflow.app.AppContext;
import com.campusflow.model.Admin;
import com.campusflow.model.Event;
import com.campusflow.model.Student;
import com.campusflow.ui.model.EventTableModel;
import com.campusflow.ui.util.SwingAsync;
import com.campusflow.ui.util.UiTheme;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.TableColumnModel;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Landing screen providing student login, student registration, administrator login,
 * and an asynchronously loaded public preview of campus events.
 */
public class AuthPanel extends JPanel {

    /**
     * Callbacks invoked on the EDT when authentication completes or status changes.
     */
    public interface AuthListener {
        void onStudentAuthenticated(Student student);

        void onAdminAuthenticated(Admin admin);

        void onStatusChanged(String message, boolean error);
    }

    private static final String EVENTS_CARD_TABLE = "TABLE";
    private static final String EVENTS_CARD_EMPTY = "EMPTY";

    private final AppContext appContext;
    private final AuthListener authListener;

    private final JTabbedPane authTabs = new JTabbedPane();

    private final JTextField studentLoginEmailField = new JTextField(20);
    private final JPasswordField studentLoginPasswordField = new JPasswordField(20);
    private final JButton studentLoginButton = UiTheme.createPrimaryButton("Login as Student");

    private final JTextField regNameField = new JTextField(20);
    private final JTextField regEmailField = new JTextField(20);
    private final JTextField regDepartmentField = new JTextField(20);
    private final JPasswordField regPasswordField = new JPasswordField(20);
    private final JButton registerButton = UiTheme.createAccentButton("Create Student Account");

    private final JTextField adminUsernameField = new JTextField(20);
    private final JPasswordField adminPasswordField = new JPasswordField(20);
    private final JButton adminLoginButton = UiTheme.createSecondaryButton("Login as Admin");

    private final EventTableModel eventTableModel = new EventTableModel();
    private final JTable eventsTable = new JTable(eventTableModel);
    private final JButton refreshEventsButton = UiTheme.createOutlineButton("Refresh");
    private final JButton emptyReloadButton = UiTheme.createPrimaryButton("Reload Events");
    private final JLabel eventsCountLabel = new JLabel("0 Events");
    private final JLabel popularEventLabel = new JLabel("Loading campus highlights...");

    private final CardLayout eventsContentLayout = new CardLayout();
    private final JPanel eventsContentPanel = new JPanel(eventsContentLayout);

    public AuthPanel(AppContext appContext, AuthListener authListener) {
        this.appContext = appContext;
        this.authListener = authListener;
        buildLayout();
        wireActions();
    }

    /**
     * Fetches public events, confirmed counts, and the most popular event off the EDT.
     */
    public void loadPublicEvents() {
        SwingAsync.run(
                this,
                () -> {
                    List<Event> events = appContext.getEventService().getAllEvents();
                    Map<Integer, Integer> counts = appContext.getRegistrationService().getConfirmedCountsByEvent();
                    Optional<Event> popular = appContext.getRegistrationService().getMostPopularEvent();
                    return new PublicEventsSnapshot(events, counts, popular);
                },
                snapshot -> {
                    eventTableModel.setData(snapshot.events(), snapshot.counts());
                    int count = snapshot.events().size();
                    eventsCountLabel.setText(count + (count == 1 ? " Event" : " Events"));
                    eventsContentLayout.show(
                            eventsContentPanel,
                            count == 0 ? EVENTS_CARD_EMPTY : EVENTS_CARD_TABLE);
                    updatePopularEventBanner(snapshot.popular(), snapshot.counts());
                    notifyStatus("Loaded " + count + " campus event(s).", false);
                },
                error -> {
                    popularEventLabel.setText("Most popular event is currently unavailable.");
                    eventsContentLayout.show(eventsContentPanel, EVENTS_CARD_EMPTY);
                    String message = SwingAsync.formatErrorMessage(error);
                    notifyStatus(message, true);
                    SwingAsync.showError(this, "Unable to Load Events", message);
                },
                null,
                refreshEventsButton, emptyReloadButton
        );
    }

    public EventTableModel getEventTableModel() {
        return eventTableModel;
    }

    public JTabbedPane getAuthTabs() {
        return authTabs;
    }

    private void buildLayout() {
        setLayout(new BorderLayout(20, 20));
        UiTheme.markRole(this, UiTheme.ROLE_MAIN_BG);
        setBorder(BorderFactory.createEmptyBorder(20, 22, 20, 22));

        JPanel authCard = buildAuthCard();
        authCard.setPreferredSize(new Dimension(395, 0));

        JPanel eventsCard = buildPublicEventsCard();

        add(authCard, BorderLayout.WEST);
        add(eventsCard, BorderLayout.CENTER);
    }

    private JPanel buildAuthCard() {
        JPanel card = UiTheme.createCardPanel(20);
        card.setLayout(new BorderLayout(0, 14));

        JPanel branding = new JPanel(new GridLayout(2, 1, 0, 4));
        branding.setOpaque(false);

        JLabel title = new JLabel("Welcome to CampusFlow");
        title.setFont(UiTheme.FONT_TITLE);
        UiTheme.markRole(title, UiTheme.ROLE_TEXT_PRIMARY);

        JLabel subtitle = new JLabel("Sign in or create an account to join campus events.");
        subtitle.setFont(UiTheme.FONT_SMALL);
        UiTheme.markRole(subtitle, UiTheme.ROLE_TEXT_SECONDARY);

        branding.add(title);
        branding.add(subtitle);

        UiTheme.styleTabbedPane(authTabs);
        authTabs.addTab("Student Login", buildStudentLoginTab());
        authTabs.addTab("Student Register", buildStudentRegisterTab());
        authTabs.addTab("Admin Login", buildAdminLoginTab());

        JPanel portalNote = UiTheme.createAccentBannerPanel(10);
        portalNote.setLayout(new BorderLayout(0, 2));
        JLabel noteTitle = new JLabel("Instant Campus Access");
        noteTitle.setFont(UiTheme.FONT_BADGE);
        UiTheme.markRole(noteTitle, UiTheme.ROLE_TEXT_ACCENT);

        JLabel noteBody = new JLabel("<html>Students can self-register and reserve seats in real time.</html>");
        noteBody.setFont(UiTheme.FONT_SMALL);
        UiTheme.markRole(noteBody, UiTheme.ROLE_TEXT_SECONDARY);

        portalNote.add(noteTitle, BorderLayout.NORTH);
        portalNote.add(noteBody, BorderLayout.CENTER);

        card.add(branding, BorderLayout.NORTH);
        card.add(authTabs, BorderLayout.CENTER);
        card.add(portalNote, BorderLayout.SOUTH);
        return card;
    }

    private JPanel buildStudentLoginTab() {
        JPanel panel = createFormContainer();
        GridBagConstraints gbc = createFormConstraints();

        addFormRow(panel, gbc, 0, "Email", studentLoginEmailField);
        addFormRow(panel, gbc, 1, "Password", studentLoginPasswordField);
        addActionRow(panel, gbc, 4, studentLoginButton);
        addFillerRow(panel, gbc, 5);
        return panel;
    }

    private JPanel buildStudentRegisterTab() {
        JPanel panel = createFormContainer();
        GridBagConstraints gbc = createFormConstraints();

        addFormRow(panel, gbc, 0, "Full Name", regNameField);
        addFormRow(panel, gbc, 1, "Email", regEmailField);
        addFormRow(panel, gbc, 2, "Department", regDepartmentField);
        addFormRow(panel, gbc, 3, "Password (min 6 chars)", regPasswordField);
        addActionRow(panel, gbc, 8, registerButton);
        addFillerRow(panel, gbc, 9);
        return panel;
    }

    private JPanel buildAdminLoginTab() {
        JPanel panel = createFormContainer();
        GridBagConstraints gbc = createFormConstraints();

        addFormRow(panel, gbc, 0, "Username", adminUsernameField);
        addFormRow(panel, gbc, 1, "Password", adminPasswordField);
        addActionRow(panel, gbc, 4, adminLoginButton);
        addFillerRow(panel, gbc, 5);
        return panel;
    }

    private JPanel buildPublicEventsCard() {
        JPanel card = UiTheme.createCardPanel(20);
        card.setLayout(new BorderLayout(0, 14));

        JPanel headerSection = new JPanel(new BorderLayout(0, 12));
        headerSection.setOpaque(false);

        JPanel topBar = new JPanel(new BorderLayout(12, 0));
        topBar.setOpaque(false);

        JPanel titleGroup = new JPanel(new GridLayout(2, 1, 0, 3));
        titleGroup.setOpaque(false);

        JLabel heading = new JLabel("Public Campus Events");
        heading.setFont(UiTheme.FONT_SUBTITLE);
        UiTheme.markRole(heading, UiTheme.ROLE_TEXT_PRIMARY);

        JLabel subheading = new JLabel("Live schedule and real-time seat availability");
        subheading.setFont(UiTheme.FONT_SMALL);
        UiTheme.markRole(subheading, UiTheme.ROLE_TEXT_SECONDARY);

        titleGroup.add(heading);
        titleGroup.add(subheading);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        actions.setOpaque(false);

        JPanel countPill = UiTheme.createPillContainer(6, 12);
        countPill.setLayout(new FlowLayout(FlowLayout.CENTER, 0, 0));
        eventsCountLabel.setFont(UiTheme.FONT_BADGE);
        UiTheme.markRole(eventsCountLabel, UiTheme.ROLE_TEXT_SECONDARY);
        eventsCountLabel.setBorder(BorderFactory.createEmptyBorder(0, 2, 0, 2));
        countPill.add(eventsCountLabel);

        actions.add(countPill);
        actions.add(refreshEventsButton);

        topBar.add(titleGroup, BorderLayout.CENTER);
        topBar.add(actions, BorderLayout.EAST);

        JPanel popularBanner = buildPopularBanner();

        headerSection.add(topBar, BorderLayout.NORTH);
        headerSection.add(popularBanner, BorderLayout.SOUTH);

        UiTheme.styleTable(eventsTable);
        eventsTable.setAutoCreateRowSorter(true);
        configureEventTableColumns();
        JScrollPane scrollPane = new JScrollPane(eventsTable);
        UiTheme.styleScrollPane(scrollPane);

        eventsContentPanel.setOpaque(false);
        eventsContentPanel.add(scrollPane, EVENTS_CARD_TABLE);
        eventsContentPanel.add(buildEmptyStatePanel(), EVENTS_CARD_EMPTY);
        eventsContentLayout.show(eventsContentPanel, EVENTS_CARD_TABLE);

        card.add(headerSection, BorderLayout.NORTH);
        card.add(eventsContentPanel, BorderLayout.CENTER);
        return card;
    }

    private JPanel buildPopularBanner() {
        JPanel banner = UiTheme.createAccentBannerPanel(10);
        banner.setLayout(new BorderLayout(12, 0));

        JLabel badge = new JLabel("MOST POPULAR");
        badge.setFont(UiTheme.FONT_BADGE);
        UiTheme.markRole(badge, UiTheme.ROLE_TEXT_HIGHLIGHT);

        popularEventLabel.setFont(UiTheme.FONT_BODY_BOLD);
        UiTheme.markRole(popularEventLabel, UiTheme.ROLE_TEXT_PRIMARY);

        banner.add(badge, BorderLayout.WEST);
        banner.add(popularEventLabel, BorderLayout.CENTER);
        return banner;
    }

    private JPanel buildEmptyStatePanel() {
        JPanel outer = new JPanel(new GridBagLayout());
        outer.setOpaque(false);

        JPanel inner = new JPanel();
        inner.setOpaque(false);
        inner.setLayout(new BoxLayout(inner, BoxLayout.Y_AXIS));

        JLabel emptyTitle = new JLabel("No Campus Events Scheduled Yet");
        emptyTitle.setFont(UiTheme.FONT_SUBTITLE);
        emptyTitle.setAlignmentX(Component.CENTER_ALIGNMENT);
        UiTheme.markRole(emptyTitle, UiTheme.ROLE_TEXT_PRIMARY);

        JLabel emptyHint = new JLabel("Events published by administrators will appear here automatically.");
        emptyHint.setFont(UiTheme.FONT_SMALL);
        emptyHint.setAlignmentX(Component.CENTER_ALIGNMENT);
        UiTheme.markRole(emptyHint, UiTheme.ROLE_TEXT_SECONDARY);

        emptyReloadButton.setAlignmentX(Component.CENTER_ALIGNMENT);

        inner.add(emptyTitle);
        inner.add(Box.createVerticalStrut(6));
        inner.add(emptyHint);
        inner.add(Box.createVerticalStrut(14));
        inner.add(emptyReloadButton);

        outer.add(inner);
        return outer;
    }

    private void configureEventTableColumns() {
        TableColumnModel columns = eventsTable.getColumnModel();
        columns.getColumn(0).setPreferredWidth(44);
        columns.getColumn(0).setMaxWidth(54);
        columns.getColumn(1).setPreferredWidth(128);
        columns.getColumn(2).setPreferredWidth(86);
        columns.getColumn(3).setPreferredWidth(134);
        columns.getColumn(4).setPreferredWidth(76);
        columns.getColumn(5).setPreferredWidth(88);
        columns.getColumn(6).setPreferredWidth(80);

        columns.getColumn(5).setCellRenderer(new SeatHighlightRenderer(false));
        columns.getColumn(6).setCellRenderer(new SeatHighlightRenderer(true));
    }

    private void wireActions() {
        studentLoginButton.addActionListener(e -> handleStudentLogin());
        studentLoginPasswordField.addActionListener(e -> handleStudentLogin());

        registerButton.addActionListener(e -> handleStudentRegistration());
        regPasswordField.addActionListener(e -> handleStudentRegistration());

        adminLoginButton.addActionListener(e -> handleAdminLogin());
        adminPasswordField.addActionListener(e -> handleAdminLogin());

        refreshEventsButton.addActionListener(e -> loadPublicEvents());
        emptyReloadButton.addActionListener(e -> loadPublicEvents());
    }

    private void handleStudentLogin() {
        String email = studentLoginEmailField.getText();
        char[] rawChars = studentLoginPasswordField.getPassword();
        String password = new String(rawChars);
        Arrays.fill(rawChars, '\0');

        SwingAsync.run(
                this,
                () -> appContext.getStudentService().login(email, password),
                student -> {
                    notifyStatus("Signed in as student: " + student.getName(), false);
                    if (authListener != null) {
                        authListener.onStudentAuthenticated(student);
                    }
                },
                error -> {
                    String message = SwingAsync.formatErrorMessage(error);
                    notifyStatus(message, true);
                    SwingAsync.showError(this, "Student Login Failed", message);
                },
                () -> studentLoginPasswordField.setText(""),
                studentLoginButton, studentLoginEmailField, studentLoginPasswordField
        );
    }

    private void handleStudentRegistration() {
        String name = regNameField.getText();
        String email = regEmailField.getText();
        String department = regDepartmentField.getText();
        char[] rawChars = regPasswordField.getPassword();
        String password = new String(rawChars);
        Arrays.fill(rawChars, '\0');

        SwingAsync.run(
                this,
                () -> appContext.getStudentService().registerStudent(name, email, password, department),
                student -> {
                    regNameField.setText("");
                    regEmailField.setText("");
                    regDepartmentField.setText("");
                    studentLoginEmailField.setText(student.getEmail());
                    authTabs.setSelectedIndex(0);
                    String msg = "Registration successful! Your Student ID is " + student.getId() + ".";
                    notifyStatus(msg, false);
                    SwingAsync.showInfo(this, "Registration Complete", msg + "\nYou can now sign in.");
                },
                error -> {
                    String message = SwingAsync.formatErrorMessage(error);
                    notifyStatus(message, true);
                    SwingAsync.showError(this, "Registration Failed", message);
                },
                () -> regPasswordField.setText(""),
                registerButton, regNameField, regEmailField, regDepartmentField, regPasswordField
        );
    }

    private void handleAdminLogin() {
        String username = adminUsernameField.getText();
        char[] rawChars = adminPasswordField.getPassword();
        String password = new String(rawChars);
        Arrays.fill(rawChars, '\0');

        SwingAsync.run(
                this,
                () -> appContext.getAdminService().login(username, password),
                admin -> {
                    notifyStatus("Signed in as administrator: " + admin.getUsername(), false);
                    if (authListener != null) {
                        authListener.onAdminAuthenticated(admin);
                    }
                },
                error -> {
                    String message = SwingAsync.formatErrorMessage(error);
                    notifyStatus(message, true);
                    SwingAsync.showError(this, "Admin Login Failed", message);
                },
                () -> adminPasswordField.setText(""),
                adminLoginButton, adminUsernameField, adminPasswordField
        );
    }

    private void updatePopularEventBanner(Optional<Event> popular, Map<Integer, Integer> counts) {
        if (popular.isEmpty()) {
            popularEventLabel.setText("No confirmed event registrations yet");
            return;
        }
        Event event = popular.get();
        int count = counts.getOrDefault(event.getId(), 0);
        popularEventLabel.setText(
                event.getTitle() + "  ·  " + event.getVenue() + "  ·  "
                        + count + " / " + event.getCapacity() + " registered");
    }

    private void notifyStatus(String message, boolean error) {
        if (authListener != null) {
            authListener.onStatusChanged(message, error);
        }
    }

    private static JPanel createFormContainer() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setOpaque(false);
        panel.setBorder(BorderFactory.createEmptyBorder(10, 2, 4, 2));
        return panel;
    }

    private static GridBagConstraints createFormConstraints() {
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1.0;
        return gbc;
    }

    private static void addFormRow(JPanel panel, GridBagConstraints gbc, int row, String labelText, JTextField field) {
        gbc.gridx = 0;
        gbc.gridy = row * 2;
        gbc.gridwidth = 2;
        gbc.insets = new Insets(row == 0 ? 0 : 10, 0, 4, 0);
        JLabel label = new JLabel(labelText);
        label.setFont(UiTheme.FONT_BODY_BOLD);
        UiTheme.markRole(label, UiTheme.ROLE_TEXT_PRIMARY);
        panel.add(label, gbc);

        gbc.gridy = row * 2 + 1;
        gbc.insets = new Insets(0, 0, 0, 0);
        UiTheme.styleTextInput(field);
        field.setPreferredSize(new Dimension(0, 38));
        panel.add(field, gbc);
    }

    private static void addActionRow(JPanel panel, GridBagConstraints gbc, int gridY, JButton button) {
        gbc.gridx = 0;
        gbc.gridy = gridY;
        gbc.gridwidth = 2;
        gbc.insets = new Insets(16, 0, 0, 0);
        button.setPreferredSize(new Dimension(0, 40));
        panel.add(button, gbc);
    }

    private static void addFillerRow(JPanel panel, GridBagConstraints gbc, int gridY) {
        gbc.gridx = 0;
        gbc.gridy = gridY;
        gbc.gridwidth = 2;
        gbc.weighty = 1.0;
        gbc.fill = GridBagConstraints.BOTH;
        panel.add(Box.createVerticalGlue(), gbc);
    }

    /**
     * Highlights registration counts and available seats with subtle semantic colors.
     */
    private static final class SeatHighlightRenderer extends DefaultTableCellRenderer {
        private final boolean availabilityColumn;

        SeatHighlightRenderer(boolean availabilityColumn) {
            this.availabilityColumn = availabilityColumn;
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value,
                                                       boolean isSelected, boolean hasFocus,
                                                       int row, int column) {
            JLabel label = (JLabel) super.getTableCellRendererComponent(
                    table, value, isSelected, false, row, column);
            UiTheme.Palette p = UiTheme.palette();
            boolean night = UiTheme.getMode() == UiTheme.Mode.NIGHT;

            label.setHorizontalAlignment(SwingConstants.CENTER);
            label.setFont(UiTheme.FONT_BODY_BOLD);
            label.setBorder(BorderFactory.createEmptyBorder(0, 7, 0, 7));

            if (isSelected) {
                label.setBackground(p.tableSelectionBackground());
            } else {
                Color alt = night ? new Color(43, 44, 60) : new Color(248, 248, 255);
                label.setBackground(row % 2 == 1 ? alt : p.cardBackground());
            }

            if (value instanceof Integer count) {
                if (availabilityColumn) {
                    if (count <= 0) {
                        label.setText("Full");
                        label.setForeground(p.danger());
                    } else if (count <= 5) {
                        label.setForeground(night ? Color.decode("#FBBF24") : Color.decode("#D97706"));
                    } else {
                        label.setForeground(night ? Color.decode("#34D399") : Color.decode("#059669"));
                    }
                } else {
                    label.setForeground(count > 0 ? p.primaryAccent() : p.secondaryText());
                }
            } else {
                label.setForeground(p.primaryText());
            }
            return label;
        }
    }

    private record PublicEventsSnapshot(
            List<Event> events,
            Map<Integer, Integer> counts,
            Optional<Event> popular) {
    }
}
