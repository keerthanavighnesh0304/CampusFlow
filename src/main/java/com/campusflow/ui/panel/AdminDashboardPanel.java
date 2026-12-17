package com.campusflow.ui.panel;

import com.campusflow.app.AppContext;
import com.campusflow.model.Admin;
import com.campusflow.model.Event;
import com.campusflow.model.Registration;
import com.campusflow.model.Student;
import com.campusflow.ui.component.CapacityBar;
import com.campusflow.ui.component.CapacityUtilizationChart;
import com.campusflow.ui.component.MetricCard;
import com.campusflow.ui.component.SidebarNavButton;
import com.campusflow.ui.component.VectorIcon;
import com.campusflow.ui.dialog.EventFormDialog;
import com.campusflow.ui.dialog.ParticipantsDialog;
import com.campusflow.ui.model.EventTableModel;
import com.campusflow.ui.model.ParticipantTableModel;
import com.campusflow.ui.util.SwingAsync;
import com.campusflow.ui.util.UiTheme;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSeparator;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.table.TableColumnModel;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Modern Administrator Workspace Dashboard featuring a branded sidebar, quick-action operations
 * header, analytics KPI cards, custom Java 2D capacity utilization visualization, upcoming events
 * and recent registrations feeds, event management table, participant roster inspection, and
 * most popular event showcase.
 */
public class AdminDashboardPanel extends JPanel {

    public static final String SECTION_OVERVIEW = "OVERVIEW";
    public static final String SECTION_MANAGE_EVENTS = "MANAGE_EVENTS";
    public static final String SECTION_PARTICIPANTS = "PARTICIPANTS";
    public static final String SECTION_POPULAR = "POPULAR";

    private static final DateTimeFormatter HERO_DATE_FORMAT = DateTimeFormatter.ofPattern("EEEE, MMM d, yyyy");

    /**
     * Callbacks invoked on the EDT for status updates and session logout.
     */
    public interface DashboardListener {
        void onStatusChanged(String message, boolean error);

        void onLogout();
    }

    /**
     * Aggregated overview metrics computed from persisted events and confirmed counts.
     */
    public record AdminOverviewStats(
            int totalEvents,
            int totalConfirmedRegistrations,
            int totalAvailableSeats,
            String mostPopularTitle) {
    }

    private final AppContext appContext;
    private final Admin admin;
    private final DashboardListener listener;

    private final CardLayout sectionLayout = new CardLayout();
    private final JPanel sectionContainer = new JPanel(sectionLayout);

    // Sidebar navigation
    private final SidebarNavButton navOverviewButton = new SidebarNavButton("Overview", VectorIcon.Kind.OVERVIEW);
    private final SidebarNavButton navManageEventsButton = new SidebarNavButton("Manage Events", VectorIcon.Kind.EVENTS);
    private final SidebarNavButton navParticipantsButton = new SidebarNavButton("Registered Participants", VectorIcon.Kind.USERS);
    private final SidebarNavButton navPopularButton = new SidebarNavButton("Most Popular Event", VectorIcon.Kind.STAR);
    private final JButton logoutButton = UiTheme.createDangerButton("Logout");

    // Overview: Quick Actions Hero & Metrics
    private final JLabel heroTitleLabel = new JLabel();
    private final JLabel heroSummaryLabel = new JLabel("Loading campus operations summary...");
    private final JButton quickCreateEventButton = UiTheme.createPrimaryButton("Create Event");
    private final JButton quickManageEventsButton = UiTheme.createOutlineButton("Manage Events");
    private final JButton quickViewParticipantsButton = UiTheme.createOutlineButton("View Participants");

    private final MetricCard totalEventsCard = new MetricCard(
            "Total Events", "Published campus events", VectorIcon.Kind.EVENTS,
            () -> UiTheme.palette().primaryAccent());
    private final MetricCard totalConfirmedCard = new MetricCard(
            "Confirmed", "Active student bookings", VectorIcon.Kind.CHECK,
            () -> UiTheme.getMode() == UiTheme.Mode.NIGHT ? Color.decode("#34D399") : Color.decode("#059669"));
    private final MetricCard totalAvailableCard = new MetricCard(
            "Open Seats", "Remaining capacity", VectorIcon.Kind.SEAT,
            () -> UiTheme.palette().secondaryAccent());
    private final MetricCard popularEventCard = new MetricCard(
            "Popular Event", "Highest registration count", VectorIcon.Kind.STAR,
            () -> UiTheme.palette().highlight());

    // Overview: Visualization + Upcoming + Recent Registrations
    private final CapacityUtilizationChart capacityChart = new CapacityUtilizationChart();
    private final JLabel overallUtilizationLabel = new JLabel("0% utilized");
    private final JButton refreshOverviewButton = UiTheme.createOutlineButton("Refresh");
    private final JPanel overviewUpcomingList = new JPanel();
    private final JPanel recentRegistrationsList = new JPanel();

    // Manage Events components
    private final JTextField searchField = new JTextField(18);
    private final JButton searchButton = UiTheme.createSecondaryButton("Search");
    private final JButton clearSearchButton = UiTheme.createOutlineButton("Clear");
    private final JButton refreshEventsButton = UiTheme.createOutlineButton("Refresh");
    private final JButton createEventButton = UiTheme.createPrimaryButton("Create Event");
    private final JButton updateEventButton = UiTheme.createAccentButton("Update Selected");
    private final EventTableModel manageEventTableModel = new EventTableModel();
    private final JTable manageEventsTable = new JTable(manageEventTableModel);

    // Registered Participants components
    private final EventTableModel participantEventsTableModel = new EventTableModel();
    private final JTable participantEventsTable = new JTable(participantEventsTableModel);
    private final ParticipantTableModel participantTableModel = new ParticipantTableModel();
    private final JTable participantsTable = new JTable(participantTableModel);
    private final JLabel selectedEventParticipantsLabel = new JLabel("Select an event above to view its participants.");
    private final JButton loadParticipantsButton = UiTheme.createPrimaryButton("Load Participants");
    private final JButton openParticipantsDialogButton = UiTheme.createSecondaryButton("Open in Dialog");
    private final JButton refreshParticipantEventsButton = UiTheme.createOutlineButton("Refresh");

    // Most Popular Event components
    private final JLabel popularTitleLabel = new JLabel("No confirmed registrations yet");
    private final JLabel popularDescriptionLabel = new JLabel(" ");
    private final CapacityBar popularCapacityBar = new CapacityBar();
    private final MetricCard popularVenueMetric = new MetricCard(
            "Venue", "Event location", VectorIcon.Kind.EVENTS, () -> UiTheme.palette().secondaryAccent());
    private final MetricCard popularDateMetric = new MetricCard(
            "Date & Time", "Scheduled start", VectorIcon.Kind.SEAT, () -> UiTheme.palette().primaryAccent());
    private final MetricCard popularCountMetric = new MetricCard(
            "Confirmed Registrations", "Registered vs capacity", VectorIcon.Kind.USERS, () -> UiTheme.palette().highlight());
    private final JButton refreshPopularButton = UiTheme.createOutlineButton("Refresh");

    private String currentSection = SECTION_OVERVIEW;
    private String activeSearchKeyword = "";

    public AdminDashboardPanel(AppContext appContext, Admin admin, DashboardListener listener) {
        this.appContext = appContext;
        this.admin = admin;
        this.listener = listener;

        heroTitleLabel.setText("Welcome, " + admin.getName());
        buildLayout();
        wireActions();
        switchSection(SECTION_OVERVIEW);
    }

    /**
     * Loads all admin dashboard data off the EDT and refreshes charts, feeds, and tables on the EDT.
     */
    public void loadDashboardData() {
        final String keyword = activeSearchKeyword;
        SwingAsync.run(
                this,
                () -> fetchSnapshot(keyword),
                this::applySnapshot,
                error -> {
                    String msg = SwingAsync.formatErrorMessage(error);
                    notifyStatus(msg, true);
                    SwingAsync.showError(this, "Failed to Load Admin Dashboard", msg);
                },
                null,
                searchButton, clearSearchButton, refreshEventsButton, createEventButton,
                updateEventButton, refreshParticipantEventsButton, loadParticipantsButton,
                openParticipantsDialogButton, refreshPopularButton, refreshOverviewButton,
                quickCreateEventButton
        );
    }

    /**
     * Switches the active dashboard section and updates sidebar active state.
     */
    public void switchSection(String section) {
        this.currentSection = section;
        sectionLayout.show(sectionContainer, section);

        navOverviewButton.setActive(SECTION_OVERVIEW.equals(section));
        navManageEventsButton.setActive(SECTION_MANAGE_EVENTS.equals(section));
        navParticipantsButton.setActive(SECTION_PARTICIPANTS.equals(section));
        navPopularButton.setActive(SECTION_POPULAR.equals(section));
    }

    /**
     * Computes real overview metrics from persisted events, confirmed counts, and most popular event.
     */
    public static AdminOverviewStats computeOverviewStats(List<Event> events,
                                                          Map<Integer, Integer> confirmedCounts,
                                                          Optional<Event> popularEvent) {
        int totalEvents = events != null ? events.size() : 0;
        int totalConfirmed = 0;
        int totalAvailable = 0;

        if (events != null) {
            for (Event event : events) {
                if (event == null) {
                    continue;
                }
                int confirmed = confirmedCounts != null
                        ? Math.max(0, confirmedCounts.getOrDefault(event.getId(), 0))
                        : 0;
                int available = Math.max(0, event.getCapacity() - confirmed);
                totalConfirmed += confirmed;
                totalAvailable += available;
            }
        }

        String popularTitle = (popularEvent != null && popularEvent.isPresent())
                ? popularEvent.get().getTitle()
                : "None yet";

        return new AdminOverviewStats(totalEvents, totalConfirmed, totalAvailable, popularTitle);
    }

    public String getCurrentSection() {
        return currentSection;
    }

    public EventTableModel getManageEventTableModel() {
        return manageEventTableModel;
    }

    public ParticipantTableModel getParticipantTableModel() {
        return participantTableModel;
    }

    public JTable getManageEventsTable() {
        return manageEventsTable;
    }

    private void buildLayout() {
        setLayout(new BorderLayout());
        UiTheme.markRole(this, UiTheme.ROLE_MAIN_BG);

        add(buildSidebar(), BorderLayout.WEST);

        JPanel workspace = new JPanel(new BorderLayout());
        UiTheme.markRole(workspace, UiTheme.ROLE_MAIN_BG);
        workspace.setBorder(BorderFactory.createEmptyBorder(18, 22, 18, 22));

        UiTheme.markRole(sectionContainer, UiTheme.ROLE_MAIN_BG);
        sectionContainer.add(UiTheme.createVerticalOverviewScroll(buildOverviewSection()), SECTION_OVERVIEW);
        sectionContainer.add(buildManageEventsSection(), SECTION_MANAGE_EVENTS);
        sectionContainer.add(buildParticipantsSection(), SECTION_PARTICIPANTS);
        sectionContainer.add(buildPopularEventSection(), SECTION_POPULAR);

        workspace.add(sectionContainer, BorderLayout.CENTER);
        add(workspace, BorderLayout.CENTER);
    }

    private JPanel buildSidebar() {
        JPanel sidebar = new JPanel(new BorderLayout(0, 18));
        sidebar.setPreferredSize(new Dimension(248, 0));
        UiTheme.markSidebarSurface(sidebar, 0, 0, 0, 1, 18);

        // Branding block
        JPanel brandBlock = new JPanel(new BorderLayout(10, 0));
        brandBlock.setOpaque(false);
        JComponent emblem = UiTheme.createBrandEmblem("CF", 34);
        JPanel brandText = new JPanel(new GridLayout(2, 1, 0, 1));
        brandText.setOpaque(false);
        brandText.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 10));

        JLabel brandTitle = new JLabel("CampusFlow");
        brandTitle.setFont(UiTheme.FONT_SUBTITLE);
        UiTheme.markRole(brandTitle, UiTheme.ROLE_TEXT_PRIMARY);

        JLabel portalLabel = new JLabel("Admin Portal");
        portalLabel.setFont(UiTheme.FONT_SMALL);
        UiTheme.markRole(portalLabel, UiTheme.ROLE_TEXT_ACCENT);

        brandText.add(brandTitle);
        brandText.add(portalLabel);
        brandBlock.add(emblem, BorderLayout.WEST);
        brandBlock.add(brandText, BorderLayout.CENTER);

        // Navigation items
        JPanel navList = new JPanel();
        navList.setOpaque(false);
        navList.setLayout(new BoxLayout(navList, BoxLayout.Y_AXIS));

        JLabel menuLabel = new JLabel("MANAGEMENT");
        menuLabel.setFont(UiTheme.FONT_BADGE);
        menuLabel.setBorder(BorderFactory.createEmptyBorder(4, 6, 8, 6));
        menuLabel.setAlignmentX(LEFT_ALIGNMENT);
        UiTheme.markRole(menuLabel, UiTheme.ROLE_TEXT_SECONDARY);

        navOverviewButton.setAlignmentX(LEFT_ALIGNMENT);
        navManageEventsButton.setAlignmentX(LEFT_ALIGNMENT);
        navParticipantsButton.setAlignmentX(LEFT_ALIGNMENT);
        navPopularButton.setAlignmentX(LEFT_ALIGNMENT);

        navList.add(menuLabel);
        navList.add(navOverviewButton);
        navList.add(Box.createVerticalStrut(6));
        navList.add(navManageEventsButton);
        navList.add(Box.createVerticalStrut(6));
        navList.add(navParticipantsButton);
        navList.add(Box.createVerticalStrut(6));
        navList.add(navPopularButton);
        navList.add(Box.createVerticalGlue());

        // Bottom: Admin profile card + separated logout
        JPanel footer = new JPanel();
        footer.setOpaque(false);
        footer.setLayout(new BoxLayout(footer, BoxLayout.Y_AXIS));

        JPanel profileCard = UiTheme.createUserProfileCard(
                admin.getName(), "@" + admin.getUsername(), admin.getEmail());
        profileCard.setAlignmentX(LEFT_ALIGNMENT);
        profileCard.setMaximumSize(new Dimension(Integer.MAX_VALUE, 70));

        JSeparator divider = new JSeparator();
        divider.setMaximumSize(new Dimension(Integer.MAX_VALUE, 1));

        logoutButton.setIcon(VectorIcon.white(VectorIcon.Kind.LOGOUT, 15));
        logoutButton.setIconTextGap(10);
        logoutButton.setAlignmentX(LEFT_ALIGNMENT);
        logoutButton.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));

        footer.add(profileCard);
        footer.add(Box.createVerticalStrut(12));
        footer.add(divider);
        footer.add(Box.createVerticalStrut(12));
        footer.add(logoutButton);

        sidebar.add(brandBlock, BorderLayout.NORTH);
        sidebar.add(navList, BorderLayout.CENTER);
        sidebar.add(footer, BorderLayout.SOUTH);
        return sidebar;
    }

    private JPanel buildOverviewSection() {
        JPanel overview = new JPanel(new BorderLayout(0, 14));
        UiTheme.markRole(overview, UiTheme.ROLE_MAIN_BG);

        // Top: Quick Actions Hero + 4 KPI MetricCards
        JPanel topContainer = new JPanel(new BorderLayout(0, 14));
        topContainer.setOpaque(false);
        topContainer.add(buildAdminHeroCard(), BorderLayout.NORTH);

        JPanel statsGrid = new JPanel(new GridLayout(1, 4, 14, 0));
        statsGrid.setOpaque(false);
        statsGrid.add(totalEventsCard);
        statsGrid.add(totalConfirmedCard);
        statsGrid.add(totalAvailableCard);
        statsGrid.add(popularEventCard);
        topContainer.add(statsGrid, BorderLayout.CENTER);

        // Bottom: Capacity Chart (left) + Upcoming Events & Recent Registrations (right)
        JPanel lowerSplit = new JPanel(new GridBagLayout());
        lowerSplit.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.BOTH;
        gbc.gridy = 0;
        gbc.weighty = 1.0;

        gbc.gridx = 0;
        gbc.weightx = 0.52;
        gbc.insets = new Insets(0, 0, 0, 14);
        lowerSplit.add(buildCapacityChartCard(), gbc);

        gbc.gridx = 1;
        gbc.weightx = 0.48;
        gbc.insets = new Insets(0, 0, 0, 0);
        lowerSplit.add(buildRightFeedsColumn(), gbc);

        overview.add(topContainer, BorderLayout.NORTH);
        overview.add(lowerSplit, BorderLayout.CENTER);
        return overview;
    }

    private JPanel buildAdminHeroCard() {
        JPanel hero = UiTheme.createAccentBannerPanel(16);
        hero.setLayout(new BorderLayout(0, 12));

        JPanel copy = new JPanel(new GridLayout(3, 1, 0, 3));
        copy.setOpaque(false);

        JLabel dateLabel = new JLabel(LocalDate.now().format(HERO_DATE_FORMAT).toUpperCase() + "  ·  ADMIN OPERATIONS");
        dateLabel.setFont(UiTheme.FONT_BADGE);
        UiTheme.markRole(dateLabel, UiTheme.ROLE_TEXT_ACCENT);

        heroTitleLabel.setFont(UiTheme.FONT_TITLE);
        UiTheme.markRole(heroTitleLabel, UiTheme.ROLE_TEXT_PRIMARY);

        heroSummaryLabel.setFont(UiTheme.FONT_BODY);
        UiTheme.markRole(heroSummaryLabel, UiTheme.ROLE_TEXT_SECONDARY);

        copy.add(dateLabel);
        copy.add(heroTitleLabel);
        copy.add(heroSummaryLabel);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        actions.setOpaque(false);
        quickCreateEventButton.setIcon(VectorIcon.white(VectorIcon.Kind.PLUS, 14));
        quickCreateEventButton.setIconTextGap(6);
        actions.add(quickCreateEventButton);
        actions.add(quickManageEventsButton);
        actions.add(quickViewParticipantsButton);

        hero.add(copy, BorderLayout.CENTER);
        hero.add(actions, BorderLayout.SOUTH);
        return hero;
    }

    private JPanel buildCapacityChartCard() {
        JPanel card = UiTheme.createCardPanel(16);
        card.setLayout(new BorderLayout(0, 12));

        JPanel top = new JPanel(new BorderLayout(10, 0));
        top.setOpaque(false);

        JPanel titles = new JPanel(new GridLayout(2, 1, 0, 2));
        titles.setOpaque(false);
        JLabel heading = new JLabel("Event Capacity Utilization");
        heading.setFont(UiTheme.FONT_SUBTITLE);
        UiTheme.markRole(heading, UiTheme.ROLE_TEXT_PRIMARY);
        JLabel sub = new JLabel("Bookings vs seat capacity");
        sub.setFont(UiTheme.FONT_SMALL);
        UiTheme.markRole(sub, UiTheme.ROLE_TEXT_SECONDARY);
        titles.add(heading);
        titles.add(sub);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        right.setOpaque(false);
        JPanel utilPill = UiTheme.createPillContainer(5, 10);
        utilPill.setLayout(new FlowLayout(FlowLayout.CENTER, 0, 0));
        overallUtilizationLabel.setFont(UiTheme.FONT_BADGE);
        UiTheme.markRole(overallUtilizationLabel, UiTheme.ROLE_TEXT_ACCENT);
        utilPill.add(overallUtilizationLabel);

        right.add(utilPill);
        right.add(refreshOverviewButton);

        top.add(titles, BorderLayout.CENTER);
        top.add(right, BorderLayout.EAST);

        card.add(top, BorderLayout.NORTH);
        card.add(capacityChart, BorderLayout.CENTER);
        return card;
    }

    private JPanel buildRightFeedsColumn() {
        JPanel col = new JPanel(new BorderLayout(0, 14));
        col.setOpaque(false);

        // Upcoming Events feed
        JPanel upcomingCard = UiTheme.createCardPanel(14);
        upcomingCard.setLayout(new BorderLayout(0, 8));
        JLabel upHeading = new JLabel("Upcoming Events");
        upHeading.setFont(UiTheme.FONT_SECTION);
        UiTheme.markRole(upHeading, UiTheme.ROLE_TEXT_PRIMARY);
        overviewUpcomingList.setOpaque(false);
        overviewUpcomingList.setLayout(new BoxLayout(overviewUpcomingList, BoxLayout.Y_AXIS));
        JPanel upWrapper = new JPanel(new BorderLayout());
        upWrapper.setOpaque(false);
        upWrapper.add(overviewUpcomingList, BorderLayout.NORTH);
        upcomingCard.add(upHeading, BorderLayout.NORTH);
        upcomingCard.add(upWrapper, BorderLayout.CENTER);

        // Recent Registrations feed
        JPanel recentCard = UiTheme.createCardPanel(14);
        recentCard.setLayout(new BorderLayout(0, 8));
        JLabel recHeading = new JLabel("Recent Registrations");
        recHeading.setFont(UiTheme.FONT_SECTION);
        UiTheme.markRole(recHeading, UiTheme.ROLE_TEXT_PRIMARY);
        recentRegistrationsList.setOpaque(false);
        recentRegistrationsList.setLayout(new BoxLayout(recentRegistrationsList, BoxLayout.Y_AXIS));
        JPanel recWrapper = new JPanel(new BorderLayout());
        recWrapper.setOpaque(false);
        recWrapper.add(recentRegistrationsList, BorderLayout.NORTH);
        recentCard.add(recHeading, BorderLayout.NORTH);
        recentCard.add(recWrapper, BorderLayout.CENTER);

        col.add(upcomingCard, BorderLayout.NORTH);
        col.add(recentCard, BorderLayout.CENTER);
        return col;
    }

    private JPanel buildManageEventsSection() {
        JPanel card = UiTheme.createCardPanel(18);
        card.setLayout(new BorderLayout(0, 14));

        JPanel header = new JPanel(new BorderLayout(0, 12));
        header.setOpaque(false);

        JPanel titles = new JPanel(new GridLayout(2, 1, 0, 2));
        titles.setOpaque(false);
        JLabel heading = new JLabel("Manage Campus Events");
        heading.setFont(UiTheme.FONT_TITLE);
        UiTheme.markRole(heading, UiTheme.ROLE_TEXT_PRIMARY);
        JLabel sub = new JLabel("Create new events, adjust capacities, and update schedules");
        sub.setFont(UiTheme.FONT_SMALL);
        UiTheme.markRole(sub, UiTheme.ROLE_TEXT_SECONDARY);
        titles.add(heading);
        titles.add(sub);

        JPanel toolbar = new JPanel(new BorderLayout(10, 8));
        toolbar.setOpaque(false);

        JPanel searchGroup = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        searchGroup.setOpaque(false);
        UiTheme.styleTextInput(searchField);
        searchField.setPreferredSize(new Dimension(180, 36));
        searchButton.setIcon(VectorIcon.white(VectorIcon.Kind.SEARCH, 14));
        searchButton.setIconTextGap(6);

        searchGroup.add(searchField);
        searchGroup.add(searchButton);
        searchGroup.add(clearSearchButton);
        searchGroup.add(refreshEventsButton);

        JPanel actionGroup = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actionGroup.setOpaque(false);
        createEventButton.setIcon(VectorIcon.white(VectorIcon.Kind.PLUS, 14));
        createEventButton.setIconTextGap(6);
        updateEventButton.setIcon(VectorIcon.white(VectorIcon.Kind.EDIT, 14));
        updateEventButton.setIconTextGap(6);
        actionGroup.add(createEventButton);
        actionGroup.add(updateEventButton);

        toolbar.add(searchGroup, BorderLayout.WEST);
        toolbar.add(actionGroup, BorderLayout.EAST);

        header.add(titles, BorderLayout.NORTH);
        header.add(toolbar, BorderLayout.SOUTH);

        UiTheme.styleTable(manageEventsTable);
        manageEventsTable.setAutoCreateRowSorter(true);
        configureEventColumns(manageEventsTable.getColumnModel());
        JScrollPane scrollPane = new JScrollPane(manageEventsTable);
        UiTheme.styleScrollPane(scrollPane);

        card.add(header, BorderLayout.NORTH);
        card.add(scrollPane, BorderLayout.CENTER);
        return card;
    }

    private JPanel buildParticipantsSection() {
        JPanel panel = new JPanel(new GridLayout(2, 1, 0, 14));
        UiTheme.markRole(panel, UiTheme.ROLE_MAIN_BG);

        JPanel eventsCard = UiTheme.createCardPanel(16);
        eventsCard.setLayout(new BorderLayout(0, 10));

        JPanel topBar = new JPanel(new BorderLayout());
        topBar.setOpaque(false);

        JPanel titles = new JPanel(new GridLayout(2, 1, 0, 2));
        titles.setOpaque(false);
        JLabel selectLabel = new JLabel("Registered Participants");
        selectLabel.setFont(UiTheme.FONT_SUBTITLE);
        UiTheme.markRole(selectLabel, UiTheme.ROLE_TEXT_PRIMARY);
        JLabel sub = new JLabel("Select an event below to inspect confirmed attendees");
        sub.setFont(UiTheme.FONT_SMALL);
        UiTheme.markRole(sub, UiTheme.ROLE_TEXT_SECONDARY);
        titles.add(selectLabel);
        titles.add(sub);

        JPanel btnGroup = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        btnGroup.setOpaque(false);
        openParticipantsDialogButton.setIcon(VectorIcon.white(VectorIcon.Kind.USERS, 14));
        openParticipantsDialogButton.setIconTextGap(6);
        btnGroup.add(refreshParticipantEventsButton);
        btnGroup.add(loadParticipantsButton);
        btnGroup.add(openParticipantsDialogButton);

        topBar.add(titles, BorderLayout.WEST);
        topBar.add(btnGroup, BorderLayout.EAST);

        UiTheme.styleTable(participantEventsTable);
        participantEventsTable.setAutoCreateRowSorter(true);
        configureEventColumns(participantEventsTable.getColumnModel());
        JScrollPane eventScroll = new JScrollPane(participantEventsTable);
        UiTheme.styleScrollPane(eventScroll);

        eventsCard.add(topBar, BorderLayout.NORTH);
        eventsCard.add(eventScroll, BorderLayout.CENTER);

        JPanel participantsCard = UiTheme.createCardPanel(16);
        participantsCard.setLayout(new BorderLayout(0, 10));

        selectedEventParticipantsLabel.setFont(UiTheme.FONT_BODY_BOLD);
        UiTheme.markRole(selectedEventParticipantsLabel, UiTheme.ROLE_TEXT_ACCENT);

        UiTheme.styleTable(participantsTable);
        participantsTable.setAutoCreateRowSorter(true);
        configureParticipantColumns(participantsTable.getColumnModel());
        JScrollPane participantScroll = new JScrollPane(participantsTable);
        UiTheme.styleScrollPane(participantScroll);

        participantsCard.add(selectedEventParticipantsLabel, BorderLayout.NORTH);
        participantsCard.add(participantScroll, BorderLayout.CENTER);

        panel.add(eventsCard);
        panel.add(participantsCard);
        return panel;
    }

    private JPanel buildPopularEventSection() {
        JPanel wrapper = new JPanel(new BorderLayout());
        UiTheme.markRole(wrapper, UiTheme.ROLE_MAIN_BG);

        JPanel card = UiTheme.createCardPanel(24);
        card.setLayout(new BorderLayout(0, 18));

        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);

        JPanel badgeBanner = UiTheme.createAccentBannerPanel(6);
        badgeBanner.setLayout(new FlowLayout(FlowLayout.LEFT, 6, 0));
        JLabel badge = new JLabel("MOST POPULAR CAMPUS EVENT");
        badge.setFont(UiTheme.FONT_BADGE);
        UiTheme.markRole(badge, UiTheme.ROLE_TEXT_HIGHLIGHT);
        badgeBanner.add(badge);

        top.add(badgeBanner, BorderLayout.WEST);
        top.add(refreshPopularButton, BorderLayout.EAST);

        JPanel details = new JPanel(new BorderLayout(0, 14));
        details.setOpaque(false);

        JPanel headerCopy = new JPanel(new GridLayout(2, 1, 0, 4));
        headerCopy.setOpaque(false);

        popularTitleLabel.setFont(UiTheme.FONT_TITLE);
        UiTheme.markRole(popularTitleLabel, UiTheme.ROLE_TEXT_PRIMARY);

        popularDescriptionLabel.setFont(UiTheme.FONT_BODY);
        UiTheme.markRole(popularDescriptionLabel, UiTheme.ROLE_TEXT_SECONDARY);

        headerCopy.add(popularTitleLabel);
        headerCopy.add(popularDescriptionLabel);

        JPanel metaGrid = new JPanel(new GridLayout(1, 3, 14, 0));
        metaGrid.setOpaque(false);
        metaGrid.add(popularVenueMetric);
        metaGrid.add(popularDateMetric);
        metaGrid.add(popularCountMetric);

        details.add(headerCopy, BorderLayout.NORTH);
        details.add(popularCapacityBar, BorderLayout.CENTER);
        details.add(metaGrid, BorderLayout.SOUTH);

        card.add(top, BorderLayout.NORTH);
        card.add(details, BorderLayout.CENTER);
        wrapper.add(card, BorderLayout.NORTH);
        return wrapper;
    }

    private void wireActions() {
        navOverviewButton.addActionListener(e -> switchSection(SECTION_OVERVIEW));
        navManageEventsButton.addActionListener(e -> switchSection(SECTION_MANAGE_EVENTS));
        navParticipantsButton.addActionListener(e -> switchSection(SECTION_PARTICIPANTS));
        navPopularButton.addActionListener(e -> switchSection(SECTION_POPULAR));

        quickCreateEventButton.addActionListener(e -> openCreateEventDialog());
        quickManageEventsButton.addActionListener(e -> switchSection(SECTION_MANAGE_EVENTS));
        quickViewParticipantsButton.addActionListener(e -> switchSection(SECTION_PARTICIPANTS));

        logoutButton.addActionListener(e -> {
            if (listener != null) {
                listener.onLogout();
            }
        });

        searchButton.addActionListener(e -> {
            activeSearchKeyword = searchField.getText().trim();
            loadDashboardData();
        });
        searchField.addActionListener(e -> {
            activeSearchKeyword = searchField.getText().trim();
            loadDashboardData();
        });
        clearSearchButton.addActionListener(e -> {
            searchField.setText("");
            activeSearchKeyword = "";
            loadDashboardData();
        });

        refreshEventsButton.addActionListener(e -> loadDashboardData());
        refreshParticipantEventsButton.addActionListener(e -> loadDashboardData());
        refreshPopularButton.addActionListener(e -> loadDashboardData());
        refreshOverviewButton.addActionListener(e -> loadDashboardData());

        createEventButton.addActionListener(e -> openCreateEventDialog());
        updateEventButton.addActionListener(e -> openUpdateEventDialog());

        loadParticipantsButton.addActionListener(e -> handleLoadInlineParticipants());
        openParticipantsDialogButton.addActionListener(e -> handleOpenParticipantsDialog());
    }

    private void openCreateEventDialog() {
        EventFormDialog dialog = new EventFormDialog(
                SwingUtilities.getWindowAncestor(this),
                appContext,
                admin.getId(),
                null,
                this::loadDashboardData
        );
        dialog.setVisible(true);
    }

    private void openUpdateEventDialog() {
        Event selected = getSelectedEvent(manageEventsTable, manageEventTableModel);
        if (selected == null) {
            SwingAsync.showInfo(this, "No Event Selected", "Please select an event from the table to update.");
            return;
        }
        EventFormDialog dialog = new EventFormDialog(
                SwingUtilities.getWindowAncestor(this),
                appContext,
                admin.getId(),
                selected,
                this::loadDashboardData
        );
        dialog.setVisible(true);
    }

    private void handleLoadInlineParticipants() {
        Event selected = getSelectedEvent(participantEventsTable, participantEventsTableModel);
        if (selected == null) {
            SwingAsync.showInfo(this, "No Event Selected", "Please select an event above to view participants.");
            return;
        }
        SwingAsync.run(
                this,
                () -> appContext.getRegistrationService().getRegisteredParticipants(selected.getId()),
                participants -> {
                    participantTableModel.setData(participants);
                    selectedEventParticipantsLabel.setText(
                            "Participants for '" + selected.getTitle() + "': "
                                    + participants.size() + " / " + selected.getCapacity());
                    notifyStatus("Loaded " + participants.size() + " participant(s) for " + selected.getTitle() + ".", false);
                },
                error -> {
                    String msg = SwingAsync.formatErrorMessage(error);
                    notifyStatus(msg, true);
                    SwingAsync.showError(this, "Error Loading Participants", msg);
                },
                null,
                loadParticipantsButton, openParticipantsDialogButton
        );
    }

    private void handleOpenParticipantsDialog() {
        Event selected = getSelectedEvent(participantEventsTable, participantEventsTableModel);
        if (selected == null) {
            SwingAsync.showInfo(this, "No Event Selected", "Please select an event above first.");
            return;
        }
        ParticipantsDialog dialog = new ParticipantsDialog(
                SwingUtilities.getWindowAncestor(this), appContext, selected);
        dialog.setVisible(true);
    }

    private Event getSelectedEvent(JTable table, EventTableModel model) {
        int viewRow = table.getSelectedRow();
        if (viewRow < 0) {
            return null;
        }
        int modelRow = table.convertRowIndexToModel(viewRow);
        return model.getEventAt(modelRow);
    }

    private AdminSnapshot fetchSnapshot(String keyword) {
        List<Event> allEvents = appContext.getEventService().getAllEvents();
        List<Event> filteredEvents = (keyword == null || keyword.isBlank())
                ? allEvents
                : appContext.getEventService().searchEvents(keyword);
        Map<Integer, Integer> confirmedCounts = appContext.getRegistrationService().getConfirmedCountsByEvent();
        Optional<Event> popularEvent = appContext.getRegistrationService().getMostPopularEvent();

        Map<Integer, Event> eventsById = new HashMap<>();
        for (Event e : allEvents) {
            eventsById.put(e.getId(), e);
        }

        List<RecentRegistrationItem> recentRegistrations = new ArrayList<>();
        List<Student> students = appContext.getStudentService().getAllStudents();
        for (Student s : students) {
            List<Registration> regs = appContext.getRegistrationService().getRegistrationsForStudent(s.getId());
            for (Registration r : regs) {
                Event event = eventsById.get(r.getEventId());
                String eventTitle = event != null ? event.getTitle() : "Event #" + r.getEventId();
                recentRegistrations.add(new RecentRegistrationItem(r, s.getName(), eventTitle));
            }
        }
        recentRegistrations.sort(Comparator
                .comparing((RecentRegistrationItem item) -> item.registration().getRegisteredAt(),
                        Comparator.nullsLast(Comparator.reverseOrder()))
                .thenComparing(Comparator.comparingInt((RecentRegistrationItem item) -> item.registration().getId()).reversed()));

        return new AdminSnapshot(allEvents, filteredEvents, confirmedCounts, popularEvent, recentRegistrations);
    }

    private void applySnapshot(AdminSnapshot snapshot) {
        AdminOverviewStats stats = computeOverviewStats(
                snapshot.allEvents(), snapshot.confirmedCounts(), snapshot.popularEvent());

        totalEventsCard.setValue(String.valueOf(stats.totalEvents()));
        totalConfirmedCard.setValue(String.valueOf(stats.totalConfirmedRegistrations()));
        totalAvailableCard.setValue(String.valueOf(stats.totalAvailableSeats()));
        popularEventCard.setValue(stats.mostPopularTitle());

        int totalCap = stats.totalConfirmedRegistrations() + stats.totalAvailableSeats();
        int utilPct = totalCap > 0 ? (int) Math.round(stats.totalConfirmedRegistrations() * 100.0 / totalCap) : 0;
        overallUtilizationLabel.setText(utilPct + "% utilized");
        heroSummaryLabel.setText(stats.totalEvents() + " event(s)  ·  "
                + stats.totalConfirmedRegistrations() + " confirmed  ·  "
                + stats.totalAvailableSeats() + " seats available");

        capacityChart.setData(snapshot.allEvents(), snapshot.confirmedCounts());
        rebuildUpcomingEventsFeed(snapshot.allEvents(), snapshot.confirmedCounts());
        rebuildRecentRegistrationsFeed(snapshot.recentRegistrations());

        manageEventTableModel.setData(snapshot.filteredEvents(), snapshot.confirmedCounts());
        participantEventsTableModel.setData(snapshot.allEvents(), snapshot.confirmedCounts());
        participantTableModel.setData(List.of());
        selectedEventParticipantsLabel.setText("Select an event above to view its participants.");
        updatePopularSection(snapshot.popularEvent(), snapshot.confirmedCounts());

        String statusMsg = activeSearchKeyword.isBlank()
                ? "Admin dashboard synchronized (" + snapshot.allEvents().size() + " events)."
                : "Search '" + activeSearchKeyword + "' matched " + snapshot.filteredEvents().size() + " event(s).";
        notifyStatus(statusMsg, false);
    }

    private void rebuildUpcomingEventsFeed(List<Event> allEvents, Map<Integer, Integer> counts) {
        overviewUpcomingList.removeAll();
        LocalDateTime now = LocalDateTime.now();
        List<Event> upcoming = new ArrayList<>();
        for (Event e : allEvents) {
            if (e.getEventDate() != null && e.getEventDate().isAfter(now)) {
                upcoming.add(e);
            }
        }
        if (upcoming.isEmpty()) {
            JLabel empty = new JLabel("No upcoming events scheduled.");
            empty.setFont(UiTheme.FONT_SMALL);
            UiTheme.markRole(empty, UiTheme.ROLE_TEXT_SECONDARY);
            overviewUpcomingList.add(empty);
        } else {
            int limit = Math.min(2, upcoming.size());
            for (int i = 0; i < limit; i++) {
                Event e = upcoming.get(i);
                int confirmed = counts.getOrDefault(e.getId(), 0);
                JPanel row = UiTheme.createPillContainer(7, 10);
                row.setLayout(new BorderLayout(8, 2));
                row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 48));
                row.setAlignmentX(LEFT_ALIGNMENT);

                JLabel title = new JLabel(e.getTitle());
                title.setFont(UiTheme.FONT_BODY_BOLD);
                UiTheme.markRole(title, UiTheme.ROLE_TEXT_PRIMARY);

                JLabel seats = new JLabel(confirmed + "/" + e.getCapacity());
                seats.setFont(UiTheme.FONT_BADGE);
                UiTheme.markRole(seats, UiTheme.ROLE_TEXT_ACCENT);

                String dt = e.getEventDate().format(UiTheme.DATE_TIME_FORMAT);
                JLabel meta = new JLabel(dt + "  ·  " + e.getVenue());
                meta.setFont(UiTheme.FONT_SMALL);
                UiTheme.markRole(meta, UiTheme.ROLE_TEXT_SECONDARY);

                JPanel top = new JPanel(new BorderLayout());
                top.setOpaque(false);
                top.add(title, BorderLayout.CENTER);
                top.add(seats, BorderLayout.EAST);

                row.add(top, BorderLayout.NORTH);
                row.add(meta, BorderLayout.SOUTH);
                overviewUpcomingList.add(row);
                if (i < limit - 1) {
                    overviewUpcomingList.add(Box.createVerticalStrut(6));
                }
            }
        }
        overviewUpcomingList.revalidate();
        overviewUpcomingList.repaint();
    }

    private void rebuildRecentRegistrationsFeed(List<RecentRegistrationItem> items) {
        recentRegistrationsList.removeAll();
        if (items.isEmpty()) {
            JLabel empty = new JLabel("No student registrations recorded yet.");
            empty.setFont(UiTheme.FONT_SMALL);
            UiTheme.markRole(empty, UiTheme.ROLE_TEXT_SECONDARY);
            recentRegistrationsList.add(empty);
        } else {
            int limit = Math.min(2, items.size());
            for (int i = 0; i < limit; i++) {
                RecentRegistrationItem item = items.get(i);
                Registration reg = item.registration();
                boolean confirmed = reg.getStatus() == Registration.Status.CONFIRMED;
                String dt = reg.getRegisteredAt() != null
                        ? reg.getRegisteredAt().format(UiTheme.DATE_TIME_FORMAT)
                        : "";

                JPanel row = UiTheme.createPillContainer(7, 10);
                row.setLayout(new BorderLayout(8, 2));
                row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 48));
                row.setAlignmentX(LEFT_ALIGNMENT);

                JLabel title = new JLabel(item.studentName() + " → " + item.eventTitle());
                title.setFont(UiTheme.FONT_BODY_BOLD);
                UiTheme.markRole(title, UiTheme.ROLE_TEXT_PRIMARY);

                JLabel status = new JLabel(confirmed ? "Confirmed" : "Cancelled");
                status.setFont(UiTheme.FONT_BADGE);
                UiTheme.markRole(status, confirmed ? UiTheme.ROLE_TEXT_SUCCESS : UiTheme.ROLE_TEXT_HIGHLIGHT);

                JLabel meta = new JLabel(dt + "  ·  Reg #" + reg.getId());
                meta.setFont(UiTheme.FONT_SMALL);
                UiTheme.markRole(meta, UiTheme.ROLE_TEXT_SECONDARY);

                JPanel top = new JPanel(new BorderLayout());
                top.setOpaque(false);
                top.add(title, BorderLayout.CENTER);
                top.add(status, BorderLayout.EAST);

                row.add(top, BorderLayout.NORTH);
                row.add(meta, BorderLayout.SOUTH);
                recentRegistrationsList.add(row);
                if (i < limit - 1) {
                    recentRegistrationsList.add(Box.createVerticalStrut(6));
                }
            }
        }
        recentRegistrationsList.revalidate();
        recentRegistrationsList.repaint();
    }

    private void updatePopularSection(Optional<Event> popular, Map<Integer, Integer> counts) {
        if (popular.isEmpty()) {
            popularTitleLabel.setText("No confirmed registrations yet");
            popularDescriptionLabel.setText("Participants will appear here once students register for events.");
            popularCapacityBar.setProgress(0, 1);
            popularVenueMetric.setValue("-");
            popularDateMetric.setValue("-");
            popularCountMetric.setValue("0");
            return;
        }
        Event event = popular.get();
        int count = counts.getOrDefault(event.getId(), 0);
        popularTitleLabel.setText(event.getTitle());
        String desc = event.getDescription();
        popularDescriptionLabel.setText(desc != null && !desc.isBlank() ? desc : "No description provided.");
        popularCapacityBar.setProgress(count, event.getCapacity());
        popularVenueMetric.setValue(event.getVenue());
        popularDateMetric.setValue(event.getEventDate() != null
                ? event.getEventDate().format(UiTheme.DATE_TIME_FORMAT)
                : "-");
        popularCountMetric.setValue(count + " / " + event.getCapacity());
    }

    private void notifyStatus(String message, boolean error) {
        if (listener != null) {
            listener.onStatusChanged(message, error);
        }
    }

    private static void configureEventColumns(TableColumnModel columns) {
        columns.getColumn(0).setPreferredWidth(48);
        columns.getColumn(0).setMaxWidth(60);
        columns.getColumn(1).setPreferredWidth(175);
        columns.getColumn(2).setPreferredWidth(110);
        columns.getColumn(3).setPreferredWidth(135);
        columns.getColumn(4).setPreferredWidth(80);
        columns.getColumn(5).setPreferredWidth(90);
        columns.getColumn(6).setPreferredWidth(85);
        columns.getColumn(5).setCellRenderer(new UiTheme.SeatCellRenderer(false));
        columns.getColumn(6).setCellRenderer(new UiTheme.SeatCellRenderer(true));
    }

    private static void configureParticipantColumns(TableColumnModel columns) {
        columns.getColumn(0).setMinWidth(92);
        columns.getColumn(0).setPreferredWidth(98);
        columns.getColumn(0).setMaxWidth(115);
        columns.getColumn(1).setPreferredWidth(150);
        columns.getColumn(2).setPreferredWidth(235);
        columns.getColumn(3).setPreferredWidth(110);
        columns.getColumn(4).setPreferredWidth(135);
    }

    private record RecentRegistrationItem(Registration registration, String studentName, String eventTitle) {
    }

    private record AdminSnapshot(
            List<Event> allEvents,
            List<Event> filteredEvents,
            Map<Integer, Integer> confirmedCounts,
            Optional<Event> popularEvent,
            List<RecentRegistrationItem> recentRegistrations) {
    }
}
