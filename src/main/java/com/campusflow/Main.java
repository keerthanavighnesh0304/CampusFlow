package com.campusflow;

import com.campusflow.app.AppContext;
import com.campusflow.exception.CampusFlowException;
import com.campusflow.model.Admin;
import com.campusflow.model.Event;
import com.campusflow.model.Registration;
import com.campusflow.model.Student;
import com.campusflow.service.AdminService;
import com.campusflow.service.EventService;
import com.campusflow.service.RegistrationService;
import com.campusflow.service.StudentService;
import com.campusflow.ui.MainFrame;
import com.campusflow.ui.util.UiTheme;

import javax.swing.SwingUtilities;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Scanner;

/**
 * Console entry point for CampusFlow. Handles menu navigation and input/output,
 * delegating all business rules and persistence to the service and DAO layers.
 */
public class Main {

    private static final DateTimeFormatter DATE_TIME_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final Scanner scanner;
    private final AppContext appContext;
    private final StudentService studentService;
    private final AdminService adminService;
    private final EventService eventService;
    private final RegistrationService registrationService;

    public Main() {
        this(new AppContext());
    }

    public Main(AppContext appContext) {
        this.scanner = new Scanner(System.in);
        this.appContext = appContext;
        this.studentService = appContext.getStudentService();
        this.adminService = appContext.getAdminService();
        this.eventService = appContext.getEventService();
        this.registrationService = appContext.getRegistrationService();
    }

    public static void main(String[] args) {
        if (isConsoleMode(args)) {
            launchConsole();
            return;
        }
        launchSwing();
    }

    static boolean isConsoleMode(String[] args) {
        if (args == null) {
            return false;
        }
        for (String arg : args) {
            if ("--console".equalsIgnoreCase(arg)) {
                return true;
            }
        }
        return false;
    }

    private static void launchSwing() {
        AppContext context = new AppContext();
        SwingUtilities.invokeLater(() -> {
            UiTheme.initLookAndFeel();
            MainFrame frame = new MainFrame(context);
            frame.setVisible(true);
            frame.initializeAsync();
        });
    }

    private static void launchConsole() {
        new Main(new AppContext()).run();
    }

    public void run() {
        System.out.println("============================================");
        System.out.println("   Welcome to CampusFlow Event System");
        System.out.println("============================================");

        if (!initializeDatabase()) {
            return;
        }

        boolean running = true;
        while (running) {
            printMainMenu();
            String choice = readLine("Select an option: ");
            switch (choice) {
                case "1" -> handleStudentRegistration();
                case "2" -> handleStudentLogin();
                case "3" -> handleAdminLogin();
                case "4" -> displayAllEvents();
                case "5" -> handleSearchEvents();
                case "6" -> displayMostPopularEvent();
                case "0" -> {
                    System.out.println("Thank you for using CampusFlow. Goodbye!");
                    running = false;
                }
                default -> System.out.println("Invalid option. Please try again.");
            }
        }
    }

    private boolean initializeDatabase() {
        try {
            appContext.initializeDatabase();
            return true;
        } catch (CampusFlowException ex) {
            System.out.println("Database initialization error: " + ex.getMessage());
            return false;
        }
    }

    private void printMainMenu() {
        System.out.println();
        System.out.println("--- Main Menu ---");
        System.out.println("1. Student Registration");
        System.out.println("2. Student Login");
        System.out.println("3. Admin Login");
        System.out.println("4. View All Events");
        System.out.println("5. Search Events");
        System.out.println("6. View Most Popular Event");
        System.out.println("0. Exit");
    }

    private void handleStudentRegistration() {
        System.out.println("\n--- Student Registration ---");
        String name = readLine("Full Name: ");
        String email = readLine("Email: ");
        String password = readLine("Password (min 6 chars): ");
        String department = readLine("Department: ");

        try {
            Student student = studentService.registerStudent(name, email, password, department);
            System.out.println("Registration successful! Your Student ID is: " + student.getId());
        } catch (CampusFlowException ex) {
            System.out.println("Registration failed: " + ex.getMessage());
        }
    }

    private void handleStudentLogin() {
        System.out.println("\n--- Student Login ---");
        String email = readLine("Email: ");
        String password = readLine("Password: ");

        try {
            Student student = studentService.login(email, password);
            System.out.println("Welcome back, " + student.getName() + "!");
            runStudentMenu(student);
        } catch (CampusFlowException ex) {
            System.out.println("Login failed: " + ex.getMessage());
        }
    }

    private void runStudentMenu(Student student) {
        boolean loggedIn = true;
        while (loggedIn) {
            System.out.println();
            System.out.println("--- Student Menu (" + student.getName() + ") ---");
            System.out.println("1. View All Events");
            System.out.println("2. Search Events");
            System.out.println("3. Register for an Event");
            System.out.println("4. Cancel Event Registration");
            System.out.println("5. View My Registrations");
            System.out.println("6. View Most Popular Event");
            System.out.println("0. Logout");

            String choice = readLine("Select an option: ");
            switch (choice) {
                case "1" -> displayAllEvents();
                case "2" -> handleSearchEvents();
                case "3" -> handleEventRegistration(student);
                case "4" -> handleCancelRegistration(student);
                case "5" -> displayStudentRegistrations(student);
                case "6" -> displayMostPopularEvent();
                case "0" -> {
                    System.out.println("Logged out.");
                    loggedIn = false;
                }
                default -> System.out.println("Invalid option. Please try again.");
            }
        }
    }

    private void handleAdminLogin() {
        System.out.println("\n--- Admin Login ---");
        String username = readLine("Username: ");
        String password = readLine("Password: ");

        try {
            Admin admin = adminService.login(username, password);
            System.out.println("Welcome, " + admin.getName() + "!");
            runAdminMenu(admin);
        } catch (CampusFlowException ex) {
            System.out.println("Login failed: " + ex.getMessage());
        }
    }

    private void runAdminMenu(Admin admin) {
        boolean loggedIn = true;
        while (loggedIn) {
            System.out.println();
            System.out.println("--- Admin Menu (" + admin.getUsername() + ") ---");
            System.out.println("1. Create Event");
            System.out.println("2. Update Event");
            System.out.println("3. View All Events");
            System.out.println("4. Search Events");
            System.out.println("5. View Registered Participants");
            System.out.println("6. View Most Popular Event");
            System.out.println("0. Logout");

            String choice = readLine("Select an option: ");
            switch (choice) {
                case "1" -> handleCreateEvent(admin);
                case "2" -> handleUpdateEvent();
                case "3" -> displayAllEvents();
                case "4" -> handleSearchEvents();
                case "5" -> handleViewParticipants();
                case "6" -> displayMostPopularEvent();
                case "0" -> {
                    System.out.println("Logged out.");
                    loggedIn = false;
                }
                default -> System.out.println("Invalid option. Please try again.");
            }
        }
    }

    private void handleCreateEvent(Admin admin) {
        System.out.println("\n--- Create Event ---");
        try {
            String title = readLine("Title: ");
            String description = readLine("Description: ");
            String venue = readLine("Venue: ");
            LocalDateTime eventDate = readDateTime("Event Date & Time (yyyy-MM-dd HH:mm): ");
            int capacity = readPositiveInt("Capacity: ");

            Event event = eventService.createEvent(title, description, venue, eventDate, capacity, admin.getId());
            System.out.println("Event created successfully! Event ID: " + event.getId());
        } catch (CampusFlowException | IllegalArgumentException ex) {
            System.out.println("Could not create event: " + ex.getMessage());
        }
    }

    private void handleUpdateEvent() {
        System.out.println("\n--- Update Event ---");
        try {
            int eventId = readPositiveInt("Event ID to update: ");
            Event existing = eventService.getEventById(eventId);
            System.out.println("Updating: " + existing.getTitle());

            String title = readLine("New Title: ");
            String description = readLine("New Description: ");
            String venue = readLine("New Venue: ");
            LocalDateTime eventDate = readDateTime("New Date & Time (yyyy-MM-dd HH:mm): ");
            int capacity = readPositiveInt("New Capacity: ");

            int confirmedCount = registrationService.getConfirmedCount(eventId);
            Event updated = eventService.updateEvent(
                    eventId, title, description, venue, eventDate, capacity, confirmedCount);
            System.out.println("Event updated: " + updated.getTitle());
        } catch (CampusFlowException | IllegalArgumentException ex) {
            System.out.println("Could not update event: " + ex.getMessage());
        }
    }

    private void displayAllEvents() {
        System.out.println("\n--- Available Events ---");
        try {
            List<Event> events = eventService.getAllEvents();
            printEventList(events);
        } catch (CampusFlowException ex) {
            System.out.println("Error loading events: " + ex.getMessage());
        }
    }

    private void handleSearchEvents() {
        System.out.println("\n--- Search Events ---");
        String keyword = readLine("Enter keyword (title, description, or venue): ");
        try {
            List<Event> results = eventService.searchEvents(keyword);
            printEventList(results);
        } catch (CampusFlowException ex) {
            System.out.println("Search failed: " + ex.getMessage());
        }
    }

    private void handleEventRegistration(Student student) {
        System.out.println("\n--- Register for Event ---");
        try {
            int eventId = readPositiveInt("Enter Event ID: ");
            Registration registration = registrationService.registerForEvent(student.getId(), eventId);
            System.out.println("Successfully registered! Registration ID: " + registration.getId());
        } catch (CampusFlowException | IllegalArgumentException ex) {
            System.out.println("Registration failed: " + ex.getMessage());
        }
    }

    private void handleCancelRegistration(Student student) {
        System.out.println("\n--- Cancel Event Registration ---");
        try {
            int eventId = readPositiveInt("Enter Event ID: ");
            registrationService.cancelRegistration(student.getId(), eventId);
            System.out.println("Registration cancelled successfully.");
        } catch (CampusFlowException | IllegalArgumentException ex) {
            System.out.println("Cancellation failed: " + ex.getMessage());
        }
    }

    private void displayStudentRegistrations(Student student) {
        System.out.println("\n--- My Registrations ---");
        try {
            List<Registration> registrations = registrationService.getRegistrationsForStudent(student.getId());
            if (registrations.isEmpty()) {
                System.out.println("You have no event registrations.");
                return;
            }
            for (Registration registration : registrations) {
                Event event = eventService.getEventById(registration.getEventId());
                System.out.printf("Reg #%d | Event #%d: %s | %s | Status: %s%n",
                        registration.getId(),
                        event.getId(),
                        event.getTitle(),
                        event.getEventDate().format(DATE_TIME_FORMAT),
                        registration.getStatus());
            }
        } catch (CampusFlowException ex) {
            System.out.println("Error loading registrations: " + ex.getMessage());
        }
    }

    private void handleViewParticipants() {
        System.out.println("\n--- Event Participants ---");
        try {
            int eventId = readPositiveInt("Enter Event ID: ");
            Event event = eventService.getEventById(eventId);
            List<Student> participants = registrationService.getRegisteredParticipants(eventId);
            System.out.println("Participants for '" + event.getTitle() + "' ("
                    + participants.size() + "/" + event.getCapacity() + "):");
            if (participants.isEmpty()) {
                System.out.println("No confirmed participants yet.");
                return;
            }
            for (Student participant : participants) {
                System.out.printf("- ID %d | %s (%s) | Dept: %s%n",
                        participant.getId(),
                        participant.getName(),
                        participant.getEmail(),
                        participant.getDepartment());
            }
        } catch (CampusFlowException | IllegalArgumentException ex) {
            System.out.println("Error: " + ex.getMessage());
        }
    }

    private void displayMostPopularEvent() {
        System.out.println("\n--- Most Popular Event ---");
        try {
            Optional<Event> popular = registrationService.getMostPopularEvent();
            if (popular.isEmpty()) {
                System.out.println("No confirmed event registrations yet.");
                return;
            }
            Event event = popular.get();
            int count = registrationService.getConfirmedCount(event.getId());
            System.out.printf("Event #%d: %s | Venue: %s | Date: %s | Registered: %d/%d%n",
                    event.getId(),
                    event.getTitle(),
                    event.getVenue(),
                    event.getEventDate().format(DATE_TIME_FORMAT),
                    count,
                    event.getCapacity());
        } catch (CampusFlowException ex) {
            System.out.println("Error finding most popular event: " + ex.getMessage());
        }
    }

    private void printEventList(List<Event> events) {
        if (events.isEmpty()) {
            System.out.println("No events found.");
            return;
        }
        Map<Integer, Integer> confirmedCounts = registrationService.getConfirmedCountsByEvent();
        for (Event event : events) {
            int confirmed = confirmedCounts.getOrDefault(event.getId(), 0);
            int remaining = Math.max(0, event.getCapacity() - confirmed);
            System.out.printf("ID %d | %s | Venue: %s | Date: %s | Seats: %d/%d (%d left)%n",
                    event.getId(),
                    event.getTitle(),
                    event.getVenue(),
                    event.getEventDate().format(DATE_TIME_FORMAT),
                    confirmed,
                    event.getCapacity(),
                    remaining);
        }
    }

    private String readLine(String prompt) {
        System.out.print(prompt);
        return scanner.nextLine().trim();
    }

    private int readPositiveInt(String prompt) {
        String raw = readLine(prompt);
        try {
            int value = Integer.parseInt(raw);
            if (value <= 0) {
                throw new IllegalArgumentException("Please enter a positive whole number.");
            }
            return value;
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("Invalid number: '" + raw + "'.");
        }
    }

    private LocalDateTime readDateTime(String prompt) {
        String raw = readLine(prompt);
        try {
            return LocalDateTime.parse(raw, DATE_TIME_FORMAT);
        } catch (DateTimeParseException ex) {
            throw new IllegalArgumentException("Invalid date/time format. Expected yyyy-MM-dd HH:mm.");
        }
    }
}
