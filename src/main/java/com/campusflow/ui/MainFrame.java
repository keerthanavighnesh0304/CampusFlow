package com.campusflow.ui;

import com.campusflow.app.AppContext;
import com.campusflow.model.Admin;
import com.campusflow.model.Student;
import com.campusflow.ui.panel.AdminDashboardPanel;
import com.campusflow.ui.panel.AuthPanel;
import com.campusflow.ui.panel.StudentDashboardPanel;
import com.campusflow.ui.util.SwingAsync;
import com.campusflow.ui.util.UiTheme;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;

/**
 * Top-level Swing window for CampusFlow using {@link CardLayout} to navigate between
 * authentication and role-specific dashboards while retaining authenticated session state
 * and supporting live Night/Morning theme switching.
 */
public class MainFrame extends JFrame implements
        AuthPanel.AuthListener,
        StudentDashboardPanel.DashboardListener,
        AdminDashboardPanel.DashboardListener {

    public static final String CARD_AUTH = "AUTH";
    public static final String CARD_STUDENT = "STUDENT";
    public static final String CARD_ADMIN = "ADMIN";

    private static final int DEFAULT_WIDTH = 1180;
    private static final int DEFAULT_HEIGHT = 780;
    private static final int MIN_WIDTH = 960;
    private static final int MIN_HEIGHT = 620;

    private final AppContext appContext;
    private final CardLayout cardLayout = new CardLayout();
    private final JPanel cardContainer = new JPanel(cardLayout);

    private final JLabel brandLabel = new JLabel("CampusFlow");
    private final JLabel brandSubtitleLabel = new JLabel("Campus Event Management");
    private final JLabel headerSessionLabel = new JLabel("Guest View");
    private final JButton themeToggleButton = UiTheme.createOutlineButton("");
    private final JLabel statusLabel = new JLabel("Initializing...");

    private final AuthPanel authPanel;
    private StudentDashboardPanel studentDashboardPanel;
    private AdminDashboardPanel adminDashboardPanel;

    private Student currentStudent;
    private Admin currentAdmin;
    private boolean dialogsEnabled = true;

    public MainFrame(AppContext appContext) {
        super("CampusFlow");
        this.appContext = appContext;
        this.authPanel = new AuthPanel(appContext, this);

        configureWindow();
        buildLayout();
        updateThemeToggleLabel();
        UiTheme.applyTheme(this);
    }

    /**
     * Initializes database connectivity and seeds default admin off the EDT, then loads public events.
     */
    public void initializeAsync() {
        setStatus("Connecting to MySQL database...", false);
        SwingAsync.run(
                this,
                () -> {
                    appContext.initializeDatabase();
                    return null;
                },
                ignored -> {
                    setStatus("Connected to MySQL.", false);
                    authPanel.loadPublicEvents();
                },
                error -> {
                    String message = SwingAsync.formatErrorMessage(error);
                    setStatus("Database unavailable: " + message, true);
                    if (dialogsEnabled) {
                        SwingAsync.showError(this, "Database Initialization Failed", message);
                    }
                },
                null
        );
    }

    /**
     * Switches the visible screen card in {@link CardLayout}.
     */
    public void showScreen(String cardName) {
        cardLayout.show(cardContainer, cardName);
    }

    /**
     * Switches between Night and Morning themes and refreshes all Swing components on the EDT.
     */
    public void toggleTheme() {
        UiTheme.toggleMode();
        updateThemeToggleLabel();
        UiTheme.applyTheme(this);
    }

    /**
     * Updates the bottom status bar text and color.
     */
    public void setStatus(String message, boolean error) {
        statusLabel.setText(message != null ? message : "");
        UiTheme.markRole(statusLabel, error ? UiTheme.ROLE_TEXT_ERROR : UiTheme.ROLE_TEXT_SECONDARY);
    }

    public Student getCurrentStudent() {
        return currentStudent;
    }

    public Admin getCurrentAdmin() {
        return currentAdmin;
    }

    public AuthPanel getAuthPanel() {
        return authPanel;
    }

    public StudentDashboardPanel getStudentDashboardPanel() {
        return studentDashboardPanel;
    }

    public AdminDashboardPanel getAdminDashboardPanel() {
        return adminDashboardPanel;
    }

    public JButton getThemeToggleButton() {
        return themeToggleButton;
    }

    @Override
    public void onStudentAuthenticated(Student student) {
        this.currentStudent = student;
        this.currentAdmin = null;
        headerSessionLabel.setText("Student: " + student.getName() + " (" + student.getDepartment() + ")");
        refreshHeaderBar();
        setStatus("Authenticated as student " + student.getName() + ".", false);

        clearDashboards();
        studentDashboardPanel = new StudentDashboardPanel(appContext, student, this);
        cardContainer.add(studentDashboardPanel, CARD_STUDENT);
        UiTheme.applyTheme(studentDashboardPanel);
        showScreen(CARD_STUDENT);
        if (appContext.getDatabaseConnection().isConfigured()) {
            studentDashboardPanel.loadDashboardData();
        }
    }

    @Override
    public void onLogout() {
        this.currentStudent = null;
        this.currentAdmin = null;
        clearDashboards();
        headerSessionLabel.setText("Guest View");
        refreshHeaderBar();
        showScreen(CARD_AUTH);
        setStatus("Signed out.", false);
        if (appContext.getDatabaseConnection().isConfigured()) {
            authPanel.loadPublicEvents();
        }
    }

    @Override
    public void onAdminAuthenticated(Admin admin) {
        this.currentAdmin = admin;
        this.currentStudent = null;
        headerSessionLabel.setText("Admin: " + admin.getName() + " (" + admin.getUsername() + ")");
        refreshHeaderBar();
        setStatus("Authenticated as administrator " + admin.getUsername() + ".", false);

        clearDashboards();
        adminDashboardPanel = new AdminDashboardPanel(appContext, admin, this);
        cardContainer.add(adminDashboardPanel, CARD_ADMIN);
        UiTheme.applyTheme(adminDashboardPanel);
        showScreen(CARD_ADMIN);
        if (appContext.getDatabaseConnection().isConfigured()) {
            adminDashboardPanel.loadDashboardData();
        }
    }

    private void clearDashboards() {
        if (studentDashboardPanel != null) {
            cardContainer.remove(studentDashboardPanel);
            studentDashboardPanel = null;
        }
        if (adminDashboardPanel != null) {
            cardContainer.remove(adminDashboardPanel);
            adminDashboardPanel = null;
        }
    }

    @Override
    public void onStatusChanged(String message, boolean error) {
        setStatus(message, error);
    }

    void setDialogsEnabled(boolean dialogsEnabled) {
        this.dialogsEnabled = dialogsEnabled;
    }

    String getHeaderSessionText() {
        return headerSessionLabel.getText();
    }

    String getStatusText() {
        return statusLabel.getText();
    }

    private void configureWindow() {
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(DEFAULT_WIDTH, DEFAULT_HEIGHT);
        setMinimumSize(new Dimension(MIN_WIDTH, MIN_HEIGHT));
        setLocationRelativeTo(null);
    }

    private void buildLayout() {
        setLayout(new BorderLayout());
        if (getContentPane() instanceof JPanel content) {
            UiTheme.markRole(content, UiTheme.ROLE_MAIN_BG);
        }

        add(buildHeaderContainer(), BorderLayout.NORTH);

        UiTheme.markRole(cardContainer, UiTheme.ROLE_MAIN_BG);
        cardContainer.add(authPanel, CARD_AUTH);
        showScreen(CARD_AUTH);
        add(cardContainer, BorderLayout.CENTER);

        add(buildStatusBar(), BorderLayout.SOUTH);
    }

    private JPanel buildHeaderContainer() {
        JPanel container = new JPanel(new BorderLayout());
        container.add(buildHeaderBar(), BorderLayout.CENTER);
        container.add(UiTheme.createGradientAccentStrip(3), BorderLayout.SOUTH);
        return container;
    }

    private JPanel buildHeaderBar() {
        JPanel header = new JPanel(new BorderLayout(16, 0));
        UiTheme.markRole(header, UiTheme.ROLE_SIDEBAR_BG);
        header.setBorder(BorderFactory.createEmptyBorder(12, 22, 12, 22));

        JPanel brandBlock = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        brandBlock.setOpaque(false);

        JComponent emblem = UiTheme.createBrandEmblem("CF", 36);
        JPanel brandText = new JPanel(new GridLayout(2, 1, 0, 1));
        brandText.setOpaque(false);
        brandText.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 12));
        brandLabel.setFont(UiTheme.FONT_SUBTITLE);
        UiTheme.markRole(brandLabel, UiTheme.ROLE_TEXT_PRIMARY);
        brandSubtitleLabel.setFont(UiTheme.FONT_SMALL);
        UiTheme.markRole(brandSubtitleLabel, UiTheme.ROLE_TEXT_SECONDARY);
        brandSubtitleLabel.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 16));
        brandText.add(brandLabel);
        brandText.add(brandSubtitleLabel);

        brandBlock.add(emblem);
        brandBlock.add(Box.createHorizontalStrut(12));
        brandBlock.add(brandText);

        JPanel rightControls = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        rightControls.setOpaque(false);

        JPanel sessionPill = UiTheme.createPillContainer(6, 14);
        sessionPill.setLayout(new FlowLayout(FlowLayout.CENTER, 0, 0));
        headerSessionLabel.setFont(UiTheme.FONT_SMALL);
        UiTheme.markRole(headerSessionLabel, UiTheme.ROLE_TEXT_SECONDARY);
        headerSessionLabel.setBorder(BorderFactory.createEmptyBorder(0, 4, 0, 10));
        sessionPill.add(headerSessionLabel);

        themeToggleButton.setFont(UiTheme.FONT_SMALL);
        themeToggleButton.addActionListener(e -> toggleTheme());

        rightControls.add(sessionPill);
        rightControls.add(themeToggleButton);

        header.add(brandBlock, BorderLayout.CENTER);
        header.add(rightControls, BorderLayout.EAST);
        return header;
    }

    private JPanel buildStatusBar() {
        JPanel statusBar = new JPanel(new BorderLayout());
        UiTheme.markSidebarSurface(statusBar, 1, 0, 0, 0, 8);

        statusLabel.setFont(UiTheme.FONT_SMALL);
        UiTheme.markRole(statusLabel, UiTheme.ROLE_TEXT_SECONDARY);
        statusLabel.setBorder(BorderFactory.createEmptyBorder(0, 14, 0, 14));

        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        left.setOpaque(false);
        left.add(statusLabel);
        statusBar.add(left, BorderLayout.WEST);
        return statusBar;
    }

    private void refreshHeaderBar() {
        Container p = headerSessionLabel.getParent();
        while (p != null) {
            p.revalidate();
            p.repaint();
            if (p == getContentPane()) {
                break;
            }
            p = p.getParent();
        }
    }

    private void updateThemeToggleLabel() {
        UiTheme.Mode nextMode = UiTheme.getMode() == UiTheme.Mode.NIGHT
                ? UiTheme.Mode.MORNING
                : UiTheme.Mode.NIGHT;
        themeToggleButton.setText("Switch to " + nextMode.getDisplayName());
        themeToggleButton.setToolTipText("Current theme: " + UiTheme.getMode().getDisplayName());
    }
}
