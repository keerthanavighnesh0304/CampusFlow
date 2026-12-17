package com.campusflow.ui.panel;

import com.campusflow.app.AppContext;
import com.campusflow.model.Event;
import com.campusflow.model.Registration;
import com.campusflow.model.Student;
import com.campusflow.ui.component.CapacityBar;
import com.campusflow.ui.component.EventCardPanel;
import com.campusflow.ui.component.MetricCard;
import com.campusflow.ui.component.SidebarNavButton;
import com.campusflow.ui.component.VectorIcon;
import com.campusflow.ui.model.EventTableModel;
import com.campusflow.ui.model.RegistrationTableModel;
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
import javax.swing.SwingConstants;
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
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Modern Student Workspace Dashboard featuring a branded sidebar, personalized welcome hero,
 * analytics KPI cards, featured event spotlight, interactive upcoming event cards, recent activity
 * feed, searchable event catalog, registration manager, and most popular event showcase.
 */
public class StudentDashboardPanel extends JPanel {

    public static final String SECTION_OVERVIEW = "OVERVIEW";
    public static final String SECTION_BROWSE = "BROWSE";
    public static final String SECTION_REGISTRATIONS = "REGISTRATIONS";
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
     * Summary metrics computed from persisted events and registrations.
     */
    public record OverviewStats(int totalEvents, int confirmedCount, int cancelledCount, int upcomingCount) {
    }

    private final AppContext appContext;
    private final Student student;
    private final DashboardListener listener;

    private final CardLayout sectionLayout = new CardLayout();
    private final JPanel sectionContainer = new JPanel(sectionLayout);

    // Sidebar navigation
    private final SidebarNavButton navOverviewButton = new SidebarNavButton("Overview", VectorIcon.Kind.OVERVIEW);
    private final SidebarNavButton navBrowseButton = new SidebarNavButton("Browse Events", VectorIcon.Kind.EVENTS);
    private final SidebarNavButton navRegistrationsButton = new SidebarNavButton("My Registrations", VectorIcon.Kind.TICKET);
    private final SidebarNavButton navPopularButton = new SidebarNavButton("Most Popular Event", VectorIcon.Kind.STAR);
    private final JButton logoutButton = UiTheme.createDangerButton("Logout");

    // Overview: Hero & Featured
    private final JLabel heroTitleLabel = new JLabel();
    private final JLabel heroSummaryLabel = new JLabel("Loading your campus event summary...");
    private final JButton exploreEventsButton = UiTheme.createPrimaryButton("Explore Events");
    private final JButton viewMyRegsButton = UiTheme.createOutlineButton("My Registrations");

    private final JLabel featuredTitleLabel = new JLabel("No upcoming events");
    private final JLabel featuredMetaLabel = new JLabel("Check back soon for newly published events.");
    private final JLabel featuredSeatsLabel = new JLabel("-");
    private final CapacityBar featuredCapacityBar = new CapacityBar();
    private final JButton featuredRegisterButton = UiTheme.createPrimaryButton("Register");
    private Event featuredEvent;

    // Overview: Analytics KPI cards
    private final MetricCard totalEventsCard = new MetricCard(
            "All Events", "Total published", VectorIcon.Kind.EVENTS,
            () -> UiTheme.palette().primaryAccent());
    private final MetricCard confirmedCard = new MetricCard(
            "Confirmed", "Active reservations", VectorIcon.Kind.CHECK,
            () -> UiTheme.getMode() == UiTheme.Mode.NIGHT ? Color.decode("#34D399") : Color.decode("#059669"));
    private final MetricCard cancelledCard = new MetricCard(
            "Cancelled", "Available to re-join", VectorIcon.Kind.CANCEL,
            () -> UiTheme.getMode() == UiTheme.Mode.NIGHT ? Color.decode("#FBBF24") : Color.decode("#D97706"));
    private final MetricCard upcomingCard = new MetricCard(
            "Upcoming", "Scheduled ahead", VectorIcon.Kind.STAR,
            () -> UiTheme.palette().highlight());

    // Overview: Upcoming Event Cards + Recent Activity
    private final JPanel upcomingCardsGrid = new JPanel(new GridLayout(0, 2, 12, 12));
    private final JPanel recentActivityList = new JPanel();
    private final JButton overviewViewAllButton = UiTheme.createOutlineButton("View All");

    // Browse Events components
    private final JTextField searchField = new JTextField(20);
    private final JButton searchButton = UiTheme.createSecondaryButton("Search");
    private final JButton clearSearchButton = UiTheme.createOutlineButton("Clear");
    private final JButton refreshEventsButton = UiTheme.createOutlineButton("Refresh");
    private final JButton registerButton = UiTheme.createPrimaryButton("Register for Selected Event");
    private final EventTableModel browseEventTableModel = new EventTableModel();
    private final JTable browseEventsTable = new JTable(browseEventTableModel);

    // My Registrations components
    private final RegistrationTableModel registrationTableModel = new RegistrationTableModel();
    private final JTable registrationsTable = new JTable(registrationTableModel);
    private final JButton refreshRegistrationsButton = UiTheme.createOutlineButton("Refresh");
    private final JButton cancelRegistrationButton = UiTheme.createDangerButton("Cancel Registration");
    private final JLabel registrationsSummaryLabel = new JLabel("0 total");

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

    public StudentDashboardPanel(AppContext appContext, Student student, DashboardListener listener) {
        this.appContext = appContext;
        this.student = student;
        this.listener = listener;

        heroTitleLabel.setText("Welcome back, " + student.getName());
        buildLayout();
        wireActions();
        switchSection(SECTION_OVERVIEW);
    }

    /**
     * Loads all student dashboard data off the EDT and refreshes cards and tables on the EDT.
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
                    SwingAsync.showError(this, "Failed to Load Dashboard", msg);
                },
                null,
                refreshEventsButton, searchButton, clearSearchButton, registerButton,
                refreshRegistrationsButton, cancelRegistrationButton, refreshPopularButton,
                featuredRegisterButton
        );
    }

    /**
     * Switches the active dashboard section and updates sidebar active state.
     */
    public void switchSection(String section) {
        this.currentSection = section;
        sectionLayout.show(sectionContainer, section);

        navOverviewButton.setActive(SECTION_OVERVIEW.equals(section));
        navBrowseButton.setActive(SECTION_BROWSE.equals(section));
        navRegistrationsButton.setActive(SECTION_REGISTRATIONS.equals(section));
        navPopularButton.setActive(SECTION_POPULAR.equals(section));
    }

    /**
     * Computes real overview statistics from loaded events and student registrations.
     */
    public static OverviewStats computeOverviewStats(List<Event> events,
                                                     List<Registration> registrations,
                                                     LocalDateTime referenceTime) {
        int totalEvents = events != null ? events.size() : 0;
        int upcoming = 0;
        if (events != null) {
            for (Event event : events) {
                if (event != null && event.getEventDate() != null && event.getEventDate().isAfter(referenceTime)) {
                    upcoming++;
                }
            }
        }

        int confirmed = 0;
        int cancelled = 0;
        if (registrations != null) {
            for (Registration reg : registrations) {
                if (reg != null && reg.getStatus() != null) {
                    if (reg.getStatus() == Registration.Status.CONFIRMED) {
                        confirmed++;
                    } else if (reg.getStatus() == Registration.Status.CANCELLED) {
                        cancelled++;
                    }
                }
            }
        }
        return new OverviewStats(totalEvents, confirmed, cancelled, upcoming);
    }

    public String getCurrentSection() {
        return currentSection;
    }

    public EventTableModel getBrowseEventTableModel() {
        return browseEventTableModel;
    }

    public RegistrationTableModel getRegistrationTableModel() {
        return registrationTableModel;
    }

    public JTable getBrowseEventsTable() {
        return browseEventsTable;
    }

    public JTable getRegistrationsTable() {
        return registrationsTable;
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
        sectionContainer.add(buildBrowseEventsSection(), SECTION_BROWSE);
        sectionContainer.add(buildRegistrationsSection(), SECTION_REGISTRATIONS);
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

        JLabel portalLabel = new JLabel("Student Portal");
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

        JLabel menuLabel = new JLabel("NAVIGATION");
        menuLabel.setFont(UiTheme.FONT_BADGE);
        menuLabel.setBorder(BorderFactory.createEmptyBorder(4, 6, 8, 6));
        menuLabel.setAlignmentX(LEFT_ALIGNMENT);
        UiTheme.markRole(menuLabel, UiTheme.ROLE_TEXT_SECONDARY);

        navOverviewButton.setAlignmentX(LEFT_ALIGNMENT);
        navBrowseButton.setAlignmentX(LEFT_ALIGNMENT);
        navRegistrationsButton.setAlignmentX(LEFT_ALIGNMENT);
        navPopularButton.setAlignmentX(LEFT_ALIGNMENT);

        navList.add(menuLabel);
        navList.add(navOverviewButton);
        navList.add(Box.createVerticalStrut(6));
        navList.add(navBrowseButton);
        navList.add(Box.createVerticalStrut(6));
        navList.add(navRegistrationsButton);
        navList.add(Box.createVerticalStrut(6));
        navList.add(navPopularButton);
        navList.add(Box.createVerticalGlue());

        // Bottom: Student profile card + separated logout
        JPanel footer = new JPanel();
        footer.setOpaque(false);
        footer.setLayout(new BoxLayout(footer, BoxLayout.Y_AXIS));

        JPanel profileCard = UiTheme.createUserProfileCard(
                student.getName(), student.getDepartment(), student.getEmail());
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

        // Top Row: Welcome Hero (left) + Featured Event Spotlight (right)
        JPanel topSplit = new JPanel(new GridBagLayout());
        topSplit.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.BOTH;
        gbc.gridy = 0;
        gbc.weighty = 1.0;

        gbc.gridx = 0;
        gbc.weightx = 0.56;
        gbc.insets = new Insets(0, 0, 0, 14);
        topSplit.add(buildWelcomeHeroCard(), gbc);

        gbc.gridx = 1;
        gbc.weightx = 0.44;
        gbc.insets = new Insets(0, 0, 0, 0);
        topSplit.add(buildFeaturedEventCard(), gbc);

        // Middle Row: 4 Analytics KPI cards
        JPanel statsGrid = new JPanel(new GridLayout(1, 4, 14, 0));
        statsGrid.setOpaque(false);
        statsGrid.add(totalEventsCard);
        statsGrid.add(confirmedCard);
        statsGrid.add(cancelledCard);
        statsGrid.add(upcomingCard);

        JPanel topContainer = new JPanel(new BorderLayout(0, 14));
        topContainer.setOpaque(false);
        topContainer.add(topSplit, BorderLayout.NORTH);
        topContainer.add(statsGrid, BorderLayout.CENTER);

        // Bottom Split: Upcoming Events Card Grid (left) + Recent Activity (right)
        JPanel bottomSplit = new JPanel(new GridBagLayout());
        bottomSplit.setOpaque(false);

        gbc.gridx = 0;
        gbc.weightx = 0.64;
        gbc.insets = new Insets(0, 0, 0, 14);
        bottomSplit.add(buildUpcomingEventsCard(), gbc);

        gbc.gridx = 1;
        gbc.weightx = 0.36;
        gbc.insets = new Insets(0, 0, 0, 0);
        bottomSplit.add(buildRecentActivityCard(), gbc);

        overview.add(topContainer, BorderLayout.NORTH);
        overview.add(bottomSplit, BorderLayout.CENTER);
        return overview;
    }

    private JPanel buildWelcomeHeroCard() {
        JPanel hero = UiTheme.createAccentBannerPanel(18);
        hero.setLayout(new BorderLayout(0, 12));

        JPanel topMeta = new JPanel(new BorderLayout());
        topMeta.setOpaque(false);
        JLabel dateBadge = new JLabel(LocalDate.now().format(HERO_DATE_FORMAT).toUpperCase());
        dateBadge.setFont(UiTheme.FONT_BADGE);
        UiTheme.markRole(dateBadge, UiTheme.ROLE_TEXT_ACCENT);
        topMeta.add(dateBadge, BorderLayout.WEST);

        JPanel copy = new JPanel(new GridLayout(2, 1, 0, 4));
        copy.setOpaque(false);

        heroTitleLabel.setFont(UiTheme.FONT_TITLE);
        UiTheme.markRole(heroTitleLabel, UiTheme.ROLE_TEXT_PRIMARY);

        heroSummaryLabel.setFont(UiTheme.FONT_BODY);
        UiTheme.markRole(heroSummaryLabel, UiTheme.ROLE_TEXT_SECONDARY);

        copy.add(heroTitleLabel);
        copy.add(heroSummaryLabel);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        actions.setOpaque(false);
        exploreEventsButton.setIcon(VectorIcon.white(VectorIcon.Kind.EVENTS, 15));
        exploreEventsButton.setIconTextGap(8);
        actions.add(exploreEventsButton);
        actions.add(viewMyRegsButton);

        hero.add(topMeta, BorderLayout.NORTH);
        hero.add(copy, BorderLayout.CENTER);
        hero.add(actions, BorderLayout.SOUTH);
        return hero;
    }

    private JPanel buildFeaturedEventCard() {
        JPanel card = UiTheme.createCardPanel(18);
        card.setLayout(new BorderLayout(0, 10));

        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        JLabel badge = new JLabel("FEATURED UPCOMING EVENT");
        badge.setFont(UiTheme.FONT_BADGE);
        UiTheme.markRole(badge, UiTheme.ROLE_TEXT_HIGHLIGHT);
        top.add(badge, BorderLayout.WEST);

        JPanel center = new JPanel(new BorderLayout(0, 8));
        center.setOpaque(false);

        JPanel titleStack = new JPanel(new GridLayout(2, 1, 0, 3));
        titleStack.setOpaque(false);

        featuredTitleLabel.setFont(UiTheme.FONT_SUBTITLE);
        UiTheme.markRole(featuredTitleLabel, UiTheme.ROLE_TEXT_PRIMARY);

        featuredMetaLabel.setFont(UiTheme.FONT_SMALL);
        UiTheme.markRole(featuredMetaLabel, UiTheme.ROLE_TEXT_SECONDARY);

        titleStack.add(featuredTitleLabel);
        titleStack.add(featuredMetaLabel);

        center.add(titleStack, BorderLayout.NORTH);
        center.add(featuredCapacityBar, BorderLayout.SOUTH);

        JPanel bottom = new JPanel(new BorderLayout(0, 8));
        bottom.setOpaque(false);
        featuredSeatsLabel.setFont(UiTheme.FONT_SMALL);
        UiTheme.markRole(featuredSeatsLabel, UiTheme.ROLE_TEXT_SECONDARY);
        JPanel actionRow = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        actionRow.setOpaque(false);
        featuredRegisterButton.setBorder(BorderFactory.createEmptyBorder(7, 14, 7, 14));
        actionRow.add(featuredRegisterButton);
        bottom.add(featuredSeatsLabel, BorderLayout.NORTH);
        bottom.add(actionRow, BorderLayout.SOUTH);

        card.add(top, BorderLayout.NORTH);
        card.add(center, BorderLayout.CENTER);
        card.add(bottom, BorderLayout.SOUTH);
        return card;
    }

    private JPanel buildUpcomingEventsCard() {
        JPanel card = UiTheme.createCardPanel(16);
        card.setLayout(new BorderLayout(0, 12));

        JPanel header = new JPanel(new BorderLayout(10, 0));
        header.setOpaque(false);

        JPanel titles = new JPanel(new GridLayout(2, 1, 0, 2));
        titles.setOpaque(false);
        JLabel heading = new JLabel("Upcoming Events");
        heading.setFont(UiTheme.FONT_SUBTITLE);
        UiTheme.markRole(heading, UiTheme.ROLE_TEXT_PRIMARY);
        JLabel sub = new JLabel("Reserve a seat or browse the catalog");
        sub.setFont(UiTheme.FONT_SMALL);
        UiTheme.markRole(sub, UiTheme.ROLE_TEXT_SECONDARY);
        titles.add(heading);
        titles.add(sub);

        header.add(titles, BorderLayout.CENTER);
        header.add(overviewViewAllButton, BorderLayout.EAST);

        upcomingCardsGrid.setOpaque(false);
        JPanel gridWrapper = new JPanel(new BorderLayout());
        gridWrapper.setOpaque(false);
        gridWrapper.add(upcomingCardsGrid, BorderLayout.NORTH);

        card.add(header, BorderLayout.NORTH);
        card.add(gridWrapper, BorderLayout.CENTER);
        return card;
    }

    private JPanel buildRecentActivityCard() {
        JPanel card = UiTheme.createCardPanel(16);
        card.setLayout(new BorderLayout(0, 12));

        JPanel titles = new JPanel(new GridLayout(2, 1, 0, 2));
        titles.setOpaque(false);
        JLabel heading = new JLabel("Recent Activity");
        heading.setFont(UiTheme.FONT_SUBTITLE);
        UiTheme.markRole(heading, UiTheme.ROLE_TEXT_PRIMARY);
        JLabel sub = new JLabel("Your latest registrations");
        sub.setFont(UiTheme.FONT_SMALL);
        UiTheme.markRole(sub, UiTheme.ROLE_TEXT_SECONDARY);
        titles.add(heading);
        titles.add(sub);

        recentActivityList.setOpaque(false);
        recentActivityList.setLayout(new BoxLayout(recentActivityList, BoxLayout.Y_AXIS));

        JPanel listWrapper = new JPanel(new BorderLayout());
        listWrapper.setOpaque(false);
        listWrapper.add(recentActivityList, BorderLayout.NORTH);

        card.add(titles, BorderLayout.NORTH);
        card.add(listWrapper, BorderLayout.CENTER);
        return card;
    }

    private JPanel buildBrowseEventsSection() {
        JPanel card = UiTheme.createCardPanel(18);
        card.setLayout(new BorderLayout(0, 14));

        JPanel header = new JPanel(new BorderLayout(0, 12));
        header.setOpaque(false);

        JPanel titles = new JPanel(new GridLayout(2, 1, 0, 2));
        titles.setOpaque(false);
        JLabel heading = new JLabel("Browse Campus Events");
        heading.setFont(UiTheme.FONT_TITLE);
        UiTheme.markRole(heading, UiTheme.ROLE_TEXT_PRIMARY);
        JLabel sub = new JLabel("Search by title, description, or venue and reserve your seat");
        sub.setFont(UiTheme.FONT_SMALL);
        UiTheme.markRole(sub, UiTheme.ROLE_TEXT_SECONDARY);
        titles.add(heading);
        titles.add(sub);

        JPanel toolbar = new JPanel(new BorderLayout(10, 8));
        toolbar.setOpaque(false);

        JPanel searchGroup = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        searchGroup.setOpaque(false);
        UiTheme.styleTextInput(searchField);
        searchField.setPreferredSize(new Dimension(210, 36));
        searchButton.setIcon(VectorIcon.white(VectorIcon.Kind.SEARCH, 14));
        searchButton.setIconTextGap(6);

        searchGroup.add(searchField);
        searchGroup.add(searchButton);
        searchGroup.add(clearSearchButton);
        searchGroup.add(refreshEventsButton);

        JPanel actionGroup = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        actionGroup.setOpaque(false);
        registerButton.setIcon(VectorIcon.white(VectorIcon.Kind.TICKET, 15));
        registerButton.setIconTextGap(8);
        actionGroup.add(registerButton);

        toolbar.add(searchGroup, BorderLayout.WEST);
        toolbar.add(actionGroup, BorderLayout.EAST);

        header.add(titles, BorderLayout.NORTH);
        header.add(toolbar, BorderLayout.SOUTH);

        UiTheme.styleTable(browseEventsTable);
        browseEventsTable.setAutoCreateRowSorter(true);
        configureEventColumns(browseEventsTable.getColumnModel());
        JScrollPane scrollPane = new JScrollPane(browseEventsTable);
        UiTheme.styleScrollPane(scrollPane);

        card.add(header, BorderLayout.NORTH);
        card.add(scrollPane, BorderLayout.CENTER);
        return card;
    }

    private JPanel buildRegistrationsSection() {
        JPanel card = UiTheme.createCardPanel(18);
        card.setLayout(new BorderLayout(0, 14));

        JPanel toolbar = new JPanel(new BorderLayout(12, 0));
        toolbar.setOpaque(false);

        JPanel titles = new JPanel(new GridLayout(2, 1, 0, 2));
        titles.setOpaque(false);
        JLabel title = new JLabel("My Registrations");
        title.setFont(UiTheme.FONT_TITLE);
        UiTheme.markRole(title, UiTheme.ROLE_TEXT_PRIMARY);
        JLabel sub = new JLabel("Manage active bookings and cancellations");
        sub.setFont(UiTheme.FONT_SMALL);
        UiTheme.markRole(sub, UiTheme.ROLE_TEXT_SECONDARY);
        titles.add(title);
        titles.add(sub);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);

        JPanel summaryPill = UiTheme.createPillContainer(6, 12);
        summaryPill.setLayout(new FlowLayout(FlowLayout.CENTER, 0, 0));
        registrationsSummaryLabel.setFont(UiTheme.FONT_BADGE);
        UiTheme.markRole(registrationsSummaryLabel, UiTheme.ROLE_TEXT_SECONDARY);
        summaryPill.add(registrationsSummaryLabel);

        cancelRegistrationButton.setIcon(VectorIcon.white(VectorIcon.Kind.CANCEL, 14));
        cancelRegistrationButton.setIconTextGap(6);

        actions.add(summaryPill);
        actions.add(refreshRegistrationsButton);
        actions.add(cancelRegistrationButton);

        toolbar.add(titles, BorderLayout.CENTER);
        toolbar.add(actions, BorderLayout.EAST);

        UiTheme.styleTable(registrationsTable);
        registrationsTable.setAutoCreateRowSorter(true);
        configureRegistrationColumns(registrationsTable.getColumnModel());
        JScrollPane scrollPane = new JScrollPane(registrationsTable);
        UiTheme.styleScrollPane(scrollPane);

        card.add(toolbar, BorderLayout.NORTH);
        card.add(scrollPane, BorderLayout.CENTER);
        return card;
    }

    private JPanel buildPopularEventSection() {
        JPanel wrapper = new JPanel(new BorderLayout(0, 14));
        UiTheme.markRole(wrapper, UiTheme.ROLE_MAIN_BG);

        JPanel showcaseCard = UiTheme.createCardPanel(24);
        showcaseCard.setLayout(new BorderLayout(0, 18));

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

        showcaseCard.add(top, BorderLayout.NORTH);
        showcaseCard.add(details, BorderLayout.CENTER);
        wrapper.add(showcaseCard, BorderLayout.NORTH);
        return wrapper;
    }

    private void wireActions() {
        navOverviewButton.addActionListener(e -> switchSection(SECTION_OVERVIEW));
        navBrowseButton.addActionListener(e -> switchSection(SECTION_BROWSE));
        navRegistrationsButton.addActionListener(e -> switchSection(SECTION_REGISTRATIONS));
        navPopularButton.addActionListener(e -> switchSection(SECTION_POPULAR));

        exploreEventsButton.addActionListener(e -> switchSection(SECTION_BROWSE));
        overviewViewAllButton.addActionListener(e -> switchSection(SECTION_BROWSE));
        viewMyRegsButton.addActionListener(e -> switchSection(SECTION_REGISTRATIONS));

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
        refreshRegistrationsButton.addActionListener(e -> loadDashboardData());
        refreshPopularButton.addActionListener(e -> loadDashboardData());

        featuredRegisterButton.addActionListener(e -> {
            if (featuredEvent != null) {
                registerForEventAsync(featuredEvent, featuredRegisterButton);
            }
        });

        registerButton.addActionListener(e -> handleRegisterForSelectedEvent());
        cancelRegistrationButton.addActionListener(e -> handleCancelSelectedRegistration());
    }

    private void handleRegisterForSelectedEvent() {
        int viewRow = browseEventsTable.getSelectedRow();
        if (viewRow < 0) {
            SwingAsync.showInfo(this, "No Event Selected", "Please select an event from the table to register.");
            return;
        }
        int modelRow = browseEventsTable.convertRowIndexToModel(viewRow);
        Event selected = browseEventTableModel.getEventAt(modelRow);
        if (selected == null) {
            return;
        }
        registerForEventAsync(selected, registerButton);
    }

    private void registerForEventAsync(Event targetEvent, JButton sourceButton) {
        SwingAsync.run(
                this,
                () -> appContext.getRegistrationService().registerForEvent(student.getId(), targetEvent.getId()),
                registration -> {
                    String msg = "Successfully registered for '" + targetEvent.getTitle()
                            + "' (Registration #" + registration.getId() + ").";
                    notifyStatus(msg, false);
                    SwingAsync.showInfo(this, "Registration Confirmed", msg);
                    loadDashboardData();
                },
                error -> {
                    String msg = SwingAsync.formatErrorMessage(error);
                    notifyStatus(msg, true);
                    SwingAsync.showError(this, "Registration Failed", msg);
                },
                null,
                sourceButton, registerButton, featuredRegisterButton, searchButton, refreshEventsButton
        );
    }

    private void handleCancelSelectedRegistration() {
        int viewRow = registrationsTable.getSelectedRow();
        if (viewRow < 0) {
            SwingAsync.showInfo(this, "No Registration Selected", "Please select a registration row to cancel.");
            return;
        }
        int modelRow = registrationsTable.convertRowIndexToModel(viewRow);
        Registration selected = registrationTableModel.getRegistrationAt(modelRow);
        if (selected == null) {
            return;
        }
        if (selected.getStatus() != Registration.Status.CONFIRMED) {
            SwingAsync.showInfo(this, "Cannot Cancel", "Only CONFIRMED registrations can be cancelled.");
            return;
        }

        boolean confirmed = SwingAsync.confirm(
                this,
                "Confirm Cancellation",
                "Are you sure you want to cancel registration #" + selected.getId()
                        + " for Event #" + selected.getEventId() + "?");
        if (!confirmed) {
            return;
        }

        SwingAsync.run(
                this,
                () -> appContext.getRegistrationService().cancelRegistration(student.getId(), selected.getEventId()),
                cancelled -> {
                    String msg = "Registration #" + cancelled.getId() + " has been cancelled.";
                    notifyStatus(msg, false);
                    SwingAsync.showInfo(this, "Registration Cancelled", msg);
                    loadDashboardData();
                },
                error -> {
                    String msg = SwingAsync.formatErrorMessage(error);
                    notifyStatus(msg, true);
                    SwingAsync.showError(this, "Cancellation Failed", msg);
                },
                null,
                cancelRegistrationButton, refreshRegistrationsButton
        );
    }

    private DashboardSnapshot fetchSnapshot(String keyword) {
        List<Event> allEvents = appContext.getEventService().getAllEvents();
        List<Event> browseEvents = (keyword == null || keyword.isBlank())
                ? allEvents
                : appContext.getEventService().searchEvents(keyword);
        Map<Integer, Integer> confirmedCounts = appContext.getRegistrationService().getConfirmedCountsByEvent();
        List<Registration> studentRegistrations =
                appContext.getRegistrationService().getRegistrationsForStudent(student.getId());
        Optional<Event> popularEvent = appContext.getRegistrationService().getMostPopularEvent();

        Map<Integer, Event> eventsById = new HashMap<>();
        for (Event event : allEvents) {
            eventsById.put(event.getId(), event);
        }
        return new DashboardSnapshot(allEvents, browseEvents, confirmedCounts, studentRegistrations, eventsById, popularEvent);
    }

    private void applySnapshot(DashboardSnapshot snapshot) {
        LocalDateTime now = LocalDateTime.now();
        OverviewStats stats = computeOverviewStats(snapshot.allEvents(), snapshot.registrations(), now);

        totalEventsCard.setValue(String.valueOf(stats.totalEvents()));
        confirmedCard.setValue(String.valueOf(stats.confirmedCount()));
        cancelledCard.setValue(String.valueOf(stats.cancelledCount()));
        upcomingCard.setValue(String.valueOf(stats.upcomingCount()));

        heroSummaryLabel.setText(stats.confirmedCount() + " confirmed across " + stats.upcomingCount() + " upcoming events");

        Set<Integer> confirmedEventIds = new HashSet<>();
        for (Registration reg : snapshot.registrations()) {
            if (reg.getStatus() == Registration.Status.CONFIRMED) {
                confirmedEventIds.add(reg.getEventId());
            }
        }

        List<Event> upcomingEvents = new ArrayList<>();
        for (Event event : snapshot.allEvents()) {
            if (event.getEventDate() != null && event.getEventDate().isAfter(now)) {
                upcomingEvents.add(event);
            }
        }

        updateFeaturedEvent(upcomingEvents, snapshot.allEvents(), snapshot.confirmedCounts(), confirmedEventIds);
        rebuildUpcomingEventCards(upcomingEvents, snapshot.confirmedCounts(), confirmedEventIds);
        rebuildRecentActivity(snapshot.registrations(), snapshot.eventsById());

        browseEventTableModel.setData(snapshot.browseEvents(), snapshot.confirmedCounts());
        registrationTableModel.setData(snapshot.registrations(), snapshot.eventsById());
        registrationsSummaryLabel.setText(stats.confirmedCount() + " Confirmed · " + stats.cancelledCount() + " Cancelled");
        updatePopularSection(snapshot.popularEvent(), snapshot.confirmedCounts());

        String statusMsg = activeSearchKeyword.isBlank()
                ? "Dashboard synchronized (" + snapshot.allEvents().size() + " events)."
                : "Search '" + activeSearchKeyword + "' matched " + snapshot.browseEvents().size() + " event(s).";
        notifyStatus(statusMsg, false);
    }

    private void updateFeaturedEvent(List<Event> upcomingEvents,
                                     List<Event> allEvents,
                                     Map<Integer, Integer> counts,
                                     Set<Integer> confirmedEventIds) {
        Event chosen = !upcomingEvents.isEmpty()
                ? upcomingEvents.get(0)
                : (!allEvents.isEmpty() ? allEvents.get(0) : null);
        this.featuredEvent = chosen;

        if (chosen == null) {
            featuredTitleLabel.setText("No campus events available");
            featuredMetaLabel.setText("Administrators have not published upcoming events yet.");
            featuredSeatsLabel.setText("0 seats");
            featuredCapacityBar.setProgress(0, 1);
            featuredRegisterButton.setText("Unavailable");
            featuredRegisterButton.setEnabled(false);
            return;
        }

        int confirmed = counts.getOrDefault(chosen.getId(), 0);
        int cap = Math.max(1, chosen.getCapacity());
        int available = Math.max(0, cap - confirmed);
        String dateText = chosen.getEventDate() != null
                ? chosen.getEventDate().format(UiTheme.DATE_TIME_FORMAT)
                : "";

        featuredTitleLabel.setText(chosen.getTitle());
        featuredMetaLabel.setText(dateText + "  ·  " + chosen.getVenue());
        featuredCapacityBar.setProgress(confirmed, cap);
        featuredSeatsLabel.setText(confirmed + "/" + cap + " registered · " + available + " left");

        if (confirmedEventIds.contains(chosen.getId())) {
            featuredRegisterButton.setText("Registered");
            featuredRegisterButton.setEnabled(false);
        } else if (available == 0) {
            featuredRegisterButton.setText("Event Full");
            featuredRegisterButton.setEnabled(false);
        } else {
            featuredRegisterButton.setText("Register Now");
            featuredRegisterButton.setEnabled(true);
        }
    }

    private void rebuildUpcomingEventCards(List<Event> upcomingEvents,
                                           Map<Integer, Integer> counts,
                                           Set<Integer> confirmedEventIds) {
        upcomingCardsGrid.removeAll();
        if (upcomingEvents.isEmpty()) {
            upcomingCardsGrid.setLayout(new BorderLayout());
            JLabel empty = new JLabel("No upcoming events scheduled right now.");
            empty.setFont(UiTheme.FONT_BODY);
            UiTheme.markRole(empty, UiTheme.ROLE_TEXT_SECONDARY);
            empty.setBorder(BorderFactory.createEmptyBorder(20, 4, 20, 4));
            upcomingCardsGrid.add(empty, BorderLayout.CENTER);
        } else {
            upcomingCardsGrid.setLayout(new GridLayout(0, 2, 12, 12));
            int limit = Math.min(2, upcomingEvents.size());
            for (int i = 0; i < limit; i++) {
                Event event = upcomingEvents.get(i);
                int confirmed = counts.getOrDefault(event.getId(), 0);
                boolean registered = confirmedEventIds.contains(event.getId());
                upcomingCardsGrid.add(new EventCardPanel(event, confirmed, registered, this::registerForEventAsync));
            }
        }
        upcomingCardsGrid.revalidate();
        upcomingCardsGrid.repaint();
    }

    private void rebuildRecentActivity(List<Registration> registrations, Map<Integer, Event> eventsById) {
        recentActivityList.removeAll();
        if (registrations.isEmpty()) {
            JLabel empty = new JLabel("No registration activity yet.");
            empty.setFont(UiTheme.FONT_BODY);
            UiTheme.markRole(empty, UiTheme.ROLE_TEXT_SECONDARY);
            empty.setBorder(BorderFactory.createEmptyBorder(12, 2, 12, 2));
            recentActivityList.add(empty);
        } else {
            List<Registration> sorted = new ArrayList<>(registrations);
            sorted.sort(Comparator
                    .comparing(Registration::getRegisteredAt, Comparator.nullsLast(Comparator.reverseOrder()))
                    .thenComparing(Comparator.comparingInt(Registration::getId).reversed()));

            int limit = Math.min(2, sorted.size());
            for (int i = 0; i < limit; i++) {
                Registration reg = sorted.get(i);
                Event event = eventsById.get(reg.getEventId());
                String title = event != null ? event.getTitle() : "Event #" + reg.getEventId();
                String statusText = reg.getStatus() == Registration.Status.CONFIRMED ? "Confirmed" : "Cancelled";
                String timeText = reg.getRegisteredAt() != null
                        ? reg.getRegisteredAt().format(UiTheme.DATE_TIME_FORMAT)
                        : "";

                JPanel item = UiTheme.createPillContainer(8, 12);
                item.setLayout(new BorderLayout(8, 3));
                item.setMaximumSize(new Dimension(Integer.MAX_VALUE, 54));
                item.setAlignmentX(LEFT_ALIGNMENT);

                JLabel top = new JLabel(title);
                top.setFont(UiTheme.FONT_BODY_BOLD);
                top.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 8));
                UiTheme.markRole(top, UiTheme.ROLE_TEXT_PRIMARY);

                JLabel statusBadge = new JLabel(statusText);
                statusBadge.setFont(UiTheme.FONT_BADGE);
                UiTheme.markRole(statusBadge,
                        reg.getStatus() == Registration.Status.CONFIRMED
                                ? UiTheme.ROLE_TEXT_SUCCESS
                                : UiTheme.ROLE_TEXT_HIGHLIGHT);

                JLabel sub = new JLabel(timeText + "  ·  Reg #" + reg.getId());
                sub.setFont(UiTheme.FONT_SMALL);
                UiTheme.markRole(sub, UiTheme.ROLE_TEXT_SECONDARY);

                JPanel rowTop = new JPanel(new BorderLayout(8, 0));
                rowTop.setOpaque(false);
                rowTop.add(top, BorderLayout.CENTER);
                rowTop.add(statusBadge, BorderLayout.EAST);

                item.add(rowTop, BorderLayout.NORTH);
                item.add(sub, BorderLayout.SOUTH);

                recentActivityList.add(item);
                if (i < limit - 1) {
                    recentActivityList.add(Box.createVerticalStrut(8));
                }
            }
        }
        recentActivityList.revalidate();
        recentActivityList.repaint();
    }

    private void updatePopularSection(Optional<Event> popular, Map<Integer, Integer> counts) {
        if (popular.isEmpty()) {
            popularTitleLabel.setText("No confirmed registrations yet");
            popularDescriptionLabel.setText("Register for an event to see trending campus activities.");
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
        columns.getColumn(1).setPreferredWidth(180);
        columns.getColumn(2).setPreferredWidth(115);
        columns.getColumn(3).setPreferredWidth(135);
        columns.getColumn(4).setPreferredWidth(80);
        columns.getColumn(5).setPreferredWidth(90);
        columns.getColumn(6).setPreferredWidth(85);
        columns.getColumn(5).setCellRenderer(new UiTheme.SeatCellRenderer(false));
        columns.getColumn(6).setCellRenderer(new UiTheme.SeatCellRenderer(true));
    }

    private static void configureRegistrationColumns(TableColumnModel columns) {
        columns.getColumn(0).setPreferredWidth(62);
        columns.getColumn(1).setPreferredWidth(68);
        columns.getColumn(2).setPreferredWidth(175);
        columns.getColumn(3).setPreferredWidth(120);
        columns.getColumn(4).setPreferredWidth(130);
        columns.getColumn(5).setPreferredWidth(100);
        columns.getColumn(6).setPreferredWidth(130);
        columns.getColumn(5).setCellRenderer(new UiTheme.StatusCellRenderer());
    }

    private record DashboardSnapshot(
            List<Event> allEvents,
            List<Event> browseEvents,
            Map<Integer, Integer> confirmedCounts,
            List<Registration> registrations,
            Map<Integer, Event> eventsById,
            Optional<Event> popularEvent) {
    }
}
