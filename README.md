# CampusFlow

**Java-Based Campus Management and Event Registration System**

[![Java](https://img.shields.io/badge/Java-21-ED8B00?logo=openjdk&logoColor=white)](https://openjdk.org/)
[![Swing](https://img.shields.io/badge/UI-Java%20Swing-2563EB)](https://docs.oracle.com/javase/tutorial/uiswing/)
[![MySQL](https://img.shields.io/badge/Database-MySQL%208-4479A1?logo=mysql&logoColor=white)](https://www.mysql.com/)
[![JDBC](https://img.shields.io/badge/Persistence-JDBC-0F766E)](https://docs.oracle.com/javase/8/docs/technotes/guides/jdbc/)
[![Maven](https://img.shields.io/badge/Build-Maven-C71A36?logo=apachemaven&logoColor=white)](https://maven.apache.org/)
[![JUnit 5](https://img.shields.io/badge/JUnit%205-44%20Passing-25A162?logo=junit5&logoColor=white)](https://junit.org/junit5/)

CampusFlow is a Java desktop and console application for managing campus events, student registrations, seat capacities, and participant rosters backed by MySQL 8 and transactional JDBC.

---

## Table of Contents

- [Project Overview](#project-overview)
- [Features](#features)
- [Technology Stack](#technology-stack)
- [Architecture](#architecture)
- [Database Design](#database-design)
- [Installation and Setup (Windows)](#installation-and-setup-windows)
- [Running the Application](#running-the-application)
- [Screenshots](#screenshots)
- [Testing](#testing)
- [Known Limitations](#known-limitations)

---

## Project Overview

CampusFlow addresses the core coordination workflow behind university and college campus events: publishing upcoming events with strict venue capacities, preventing students from double-booking or overbooking limited seats, and giving organizers real-time visibility into confirmed participants.

- **Intended Users:**
  - **Students** who want to register an account, browse and search upcoming campus events, register or cancel registrations, and view their registration history.
  - **Administrators** who create and update events, adjust capacities safely against existing bookings, inspect registered student rosters, and track the most popular event.
- **Why It Was Built:**
  CampusFlow demonstrates clean layered Java architecture without heavy frameworks—separating Swing presentation, `SwingWorker` concurrency, domain services, JDBC Data Access Objects, and InnoDB row-locked transactions while preserving a `--console` CLI mode over the exact same backend.

---

## Features

### Student Features
- Student account registration (with email normalization and strength validation) and login.
- Browse all campus events with live confirmed and available seat counts.
- Case-insensitive keyword search across event title, description, and venue.
- Register for events with real-time capacity checks.
- Duplicate registration prevention (enforced in both transaction logic and MySQL `UNIQUE` constraint).
- View personal registration history (`CONFIRMED` and `CANCELLED` status).
- Cancel confirmed registrations and re-register later (reactivating the registration if capacity allows).
- View the most popular campus event based on confirmed registrations.

### Admin Features
- Administrator authentication backed by persisted MySQL credentials.
- Create new campus events with title, description, venue, schedule (`yyyy-MM-dd HH:mm`), and capacity.
- Update existing event details and capacity (preventing capacity reductions below already confirmed registrations).
- Search events by keyword.
- View confirmed student participants for any event inline or in a dedicated dialog (`Student ID`, `Name`, `Email`, `Department`).
- Monitor total events, confirmed registrations, available seats, and the most popular event.

### Application Features
- Java Swing desktop interface with `CardLayout` navigation and sortable `JTable` views.
- Live **Night** and **Morning** themes switchable from the application header without duplicating screens.
- Non-blocking database and hashing operations using `SwingWorker` (`SwingAsync`) to keep the Event Dispatch Thread (EDT) responsive.
- Original interactive console application preserved via `--console`.
- Persistent MySQL 8 storage via JDBC (`PreparedStatement`).
- Salted `PBKDF2WithHmacSHA256` password hashing (`65,536` iterations, 16-byte random salt, constant-time verification).

---

## Technology Stack

| Layer | Technology | Notes |
| --- | --- | --- |
| Language / Runtime | Java 21 | Tested on JDK 21 (`maven.compiler.release` 17 in `pom.xml`) |
| Desktop UI | Java Swing | Standard `javax.swing` / `java.awt` (no external UI dependencies) |
| Database | MySQL 8 | InnoDB engine (`campusflow` and `campusflow_test` schemas) |
| Database Driver | MySQL Connector/J `8.0.33` | Configured in `pom.xml` |
| Data Access | JDBC | Raw `Connection`, `PreparedStatement`, `ResultSet`, manual transactions |
| Build Tool | Apache Maven | `maven-compiler-plugin`, `maven-surefire-plugin`, `exec-maven-plugin` |
| Testing | JUnit 5 (`5.10.2`) | Unit tests, EDT/table-model tests, and MySQL integration tests |

---

## Architecture

CampusFlow follows a strict unidirectional layered architecture:

`Main` → `MainFrame` → `UI Panels / Dialogs` → `SwingAsync` → `AppContext` → `Service Layer` → `DAO Layer` → `JDBC` → `MySQL`

```mermaid
flowchart LR
    Main["Main (Swing / --console)"] --> AppCtx["AppContext (Dependency Wiring)"]
    Main --> Frame["MainFrame (CardLayout)"]
    Frame --> Auth["AuthPanel"]
    Frame --> StuDash["StudentDashboardPanel"]
    Frame --> AdmDash["AdminDashboardPanel"]
    AdmDash --> EventDlg["EventFormDialog"]
    AdmDash --> PartDlg["ParticipantsDialog"]
    Auth --> Async["SwingAsync (SwingWorker)"]
    StuDash --> Async
    AdmDash --> Async
    EventDlg --> Async
    PartDlg --> Async
    Async --> AppCtx
    AppCtx --> Services["Service Layer (Student, Admin, Event, Registration)"]
    Services --> DAOs["DAO Layer (JDBC PreparedStatement & Transactions)"]
    DAOs --> DBConn["DatabaseConnection"]
    DBConn --> MySQL[("MySQL 8 (campusflow)")]
```

### Layer Responsibilities
- **Presentation Layer (`com.campusflow.ui.*`):** `MainFrame`, `AuthPanel`, `StudentDashboardPanel`, `AdminDashboardPanel`, `EventFormDialog`, `ParticipantsDialog`, `UiTheme`, `SwingAsync`, and table models. Contains zero SQL or business rules.
- **Application Context (`com.campusflow.app.AppContext`):** Single composition root that creates `DatabaseConnection`, DAOs, and services once and passes them via constructor injection to both the Swing UI and console mode.
- **Service Layer (`com.campusflow.service.*`):** Enforces input validation, PBKDF2 authentication, capacity rules on event updates, and domain exceptions (`com.campusflow.exception.*`).
- **DAO Layer (`com.campusflow.dao.*`):** Executes parameterized SQL queries via `PreparedStatement`, maps `ResultSet` rows to POJOs, and manages explicit JDBC transactions.
- **Model Layer (`com.campusflow.model.*`):** Domain classes (`Student`, `Admin`, `Event`, `Registration` with `Registration.Status`).
- **Database Layer (`com.campusflow.util.DatabaseConnection`, `schema.sql`):** Resolves JDBC credentials from environment variables or a git-ignored `db.properties` file.

### Key Implementation Patterns
- **Dependency Injection:** `AppContext` wires all DAOs into services and injects `AppContext` into `Main`, `MainFrame`, panels, and dialogs—making services testable with in-memory DAO doubles as well as live MySQL.
- **`CardLayout`:** Used in `MainFrame` (switching between `AUTH`, `STUDENT`, and `ADMIN` views) and inside each dashboard (`Overview`, `Browse/Manage Events`, `Registrations/Participants`, `Most Popular Event`) without spawning extra windows.
- **`AbstractTableModel`:** `EventTableModel`, `RegistrationTableModel`, and `ParticipantTableModel` render pre-fetched domain lists in `JTable`s without copying `Object[][]` arrays or accessing the database during UI painting.
- **`SwingWorker` (`SwingAsync`):** Runs all service/JDBC calls on background worker threads, disables active buttons and sets `WAIT_CURSOR` while running, restores controls before executing callbacks on the EDT, and translates `CampusFlowException` messages into user-friendly dialogs.
- **`PreparedStatement`:** Used for every SQL query and `LIKE` search (with escaped wildcards) to prevent SQL injection.
- **Database Transactions:** `RegistrationDAO.registerStudent` runs under `TRANSACTION_READ_COMMITTED` with `setAutoCommit(false)` and `SELECT ... FOR UPDATE` row locking to guarantee atomic duplicate and capacity checks.

### Package Structure

```text
src/main/java/com/campusflow/
├── Main.java                       # Entry point (Swing default, --console fallback)
├── app/AppContext.java             # Dependency injection composition root
├── dao/                            # StudentDAO, AdminDAO, EventDAO, RegistrationDAO
├── exception/                      # CampusFlowException hierarchy
├── model/                          # Student, Admin, Event, Registration
├── service/                        # StudentService, AdminService, EventService, RegistrationService
├── ui/
│   ├── MainFrame.java              # Top-level JFrame, header, theme toggle, status bar
│   ├── component/                  # CapacityBar, CapacityUtilizationChart, EventCardPanel, MetricCard, SidebarNavButton, VectorIcon
│   ├── dialog/                     # EventFormDialog, ParticipantsDialog
│   ├── model/                      # EventTableModel, RegistrationTableModel, ParticipantTableModel
│   ├── panel/                      # AuthPanel, StudentDashboardPanel, AdminDashboardPanel
│   └── util/                       # SwingAsync, UiTheme (Night & Morning palettes)
└── util/                           # DatabaseConnection, PasswordUtil (PBKDF2)
```

---

## Database Design

The MySQL 8 InnoDB schema is defined in [`src/main/resources/schema.sql`](src/main/resources/schema.sql) under database `campusflow`.

| Table | Primary Key | Key Columns & Constraints | Indexes |
| --- | --- | --- | --- |
| `admins` | `id` (`AUTO_INCREMENT`) | `username` (`NOT NULL`, `UNIQUE uq_admins_username`), `name` (`NOT NULL`), `email` (`NOT NULL`, `UNIQUE uq_admins_email`), `password_hash` (`NOT NULL`), `created_at` (`TIMESTAMP`) | PK + unique indexes |
| `students` | `id` (`AUTO_INCREMENT`) | `name` (`NOT NULL`), `email` (`NOT NULL`, `UNIQUE uq_students_email`), `password_hash` (`NOT NULL`), `department` (`NOT NULL`), `created_at` (`TIMESTAMP`) | `idx_students_department (department)` |
| `events` | `id` (`AUTO_INCREMENT`) | `title` (`NOT NULL`), `description` (`TEXT`), `venue` (`NOT NULL`), `event_date` (`DATETIME NOT NULL`), `capacity` (`INT NOT NULL`, `CHECK (capacity > 0)`), `created_by_admin_id` (`FK -> admins.id ON DELETE RESTRICT ON UPDATE CASCADE`), `created_at` | `idx_events_event_date`, `idx_events_title` |
| `registrations` | `id` (`AUTO_INCREMENT`) | `student_id` (`FK -> students.id ON DELETE CASCADE`), `event_id` (`FK -> events.id ON DELETE CASCADE`), `status` (`ENUM('CONFIRMED', 'CANCELLED') DEFAULT 'CONFIRMED'`), `registered_at`, `UNIQUE uq_registrations_student_event (student_id, event_id)` | `idx_registrations_event_status`, `idx_registrations_student_status` |

### Capacity & Transaction Handling
1. `RegistrationDAO.registerStudent(studentId, eventId)` opens a JDBC transaction with `TRANSACTION_READ_COMMITTED` and `setAutoCommit(false)`.
2. It locks the target row via `SELECT title, capacity FROM events WHERE id = ? FOR UPDATE` so concurrent registration attempts serialize per event.
3. It verifies the student exists, checks any existing `(student_id, event_id)` row (`FOR UPDATE`), throws `DuplicateRegistrationException` if already `CONFIRMED`, counts active registrations with `FOR UPDATE`, and throws `EventFullException` if `confirmedCount >= capacity`.
4. If a previous `CANCELLED` registration exists for that `(student_id, event_id)`, it reactivates the row to `CONFIRMED`; otherwise it inserts a new `CONFIRMED` row and commits (rolling back on any error).

---

## Installation and Setup (Windows)

### Prerequisites
- **Java:** JDK 17 or later (verified on JDK 21)
- **Maven:** Apache Maven 3.9+
- **MySQL:** MySQL Server 8.0+ running on `localhost:3306`

### 1. Initialize the MySQL Database
Run [`src/main/resources/schema.sql`](src/main/resources/schema.sql) using the MySQL CLI (enter your MySQL password when prompted):

```powershell
mysql -h localhost -u root -p -e "SOURCE src/main/resources/schema.sql"
```

### 2. Configure Database Credentials
Never commit real credentials. `db.properties` is excluded in `.gitignore`.

**Option A — Local `db.properties` file (Recommended for local development):**
```powershell
Copy-Item db.properties.example db.properties
```
Edit `db.properties` with your MySQL username and password:
```properties
db.url=jdbc:mysql://localhost:3306/campusflow?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC
db.user=YOUR_MYSQL_USER
db.password=YOUR_MYSQL_PASSWORD
```

**Option B — Environment variables:**
```powershell
$env:CAMPUSFLOW_DB_URL = "jdbc:mysql://localhost:3306/campusflow?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC"
$env:CAMPUSFLOW_DB_USER = "YOUR_MYSQL_USER"
$env:CAMPUSFLOW_DB_PASSWORD = "YOUR_MYSQL_PASSWORD"
```

> **Initial Admin Bootstrap:** On first launch against an empty `admins` table, `AdminService.ensureDefaultAdminExists()` provisions an initial `admin` account using the password supplied via the `CAMPUSFLOW_INIT_ADMIN_PASSWORD` environment variable. Set `CAMPUSFLOW_INIT_ADMIN_PASSWORD` to a strong password before initializing a new database; if the variable is unset, the application falls back to a built-in development-only default (intended strictly for local testing—never use unconfigured defaults in shared or production environments).

---

## Running the Application

Run all commands from `C:\Projects\CampusFlow`:

- **Launch the Java Swing Desktop Application (default):**
  ```powershell
  mvn exec:java
  ```
- **Launch the Console Interface (`--console`):**
  ```powershell
  mvn exec:java "-Dexec.args=--console"
  ```
- **Run All Unit and Integration Tests:**
  ```powershell
  mvn clean test
  ```

---

## Screenshots

### Authentication & Public Events Preview
| Night Theme | Morning Theme |
| --- | --- |
| ![Authentication Night Theme](documentation/screenshots/auth-night.png) | ![Authentication Morning Theme](documentation/screenshots/auth-morning.png) |

### Student Dashboard
| Overview (Night Theme) | Overview (Morning Theme) |
| --- | --- |
| ![Student Dashboard Night Theme](documentation/screenshots/student-dashboard-night.png) | ![Student Dashboard Morning Theme](documentation/screenshots/student-dashboard-morning.png) |

### Admin Dashboard
| Overview (Night Theme) | Overview (Morning Theme) |
| --- | --- |
| ![Admin Dashboard Night Theme](documentation/screenshots/admin-dashboard-night.png) | ![Admin Dashboard Morning Theme](documentation/screenshots/admin-dashboard-morning.png) |

### Management Dialogs
| Create / Update Event Dialog (Night Theme) | Registered Participants Dialog (Morning Theme) |
| --- | --- |
| ![Create / Update Event Dialog Night Theme](documentation/screenshots/event-form-night.png) | ![Registered Participants Dialog Morning Theme](documentation/screenshots/participants-dialog-morning.png) |

---

## Testing

The Maven test suite (`mvn clean test`) executes **44 JUnit 5 tests** across unit, Swing/EDT, and live MySQL integration suites:

| Test Suite | Count | Coverage |
| --- | --- | --- |
| `CampusFlowJdbcIntegrationTest` | 6 | Live MySQL `campusflow_test` connectivity, restart persistence, event CRUD/search, duplicate prevention, 4-thread concurrent overbooking prevention, cancellation & re-registration |
| `RegistrationServiceTest` | 6 | Registration, cancellation, duplicate prevention, invalid IDs, capacity enforcement, re-registration, most popular event |
| `StudentServiceTest` | 5 | Student registration, PBKDF2 login, duplicate email rejection, input validation, missing ID lookup |
| `ModelTest` | 4 | Domain getters/setters, status transitions, password-safe `toString()` |
| `EventServiceTest` | 3 | Event creation, updates, keyword search, capacity-shrink validation |
| `AppContextTest` | 3 | Dependency wiring, unconfigured DB error handling, Swing exception formatting |
| `DashboardComponentsTest` | 3 | `MetricCard`, `CapacityBar`, `CapacityUtilizationChart`, `EventCardPanel`, `SidebarNavButton`, and `VectorIcon` theme switching, null safety, and Java 2D rendering |
| `TableModelTest` | 3 | `EventTableModel`, `RegistrationTableModel`, `ParticipantTableModel` empty/null handling, formatting, seat math |
| `AdminDashboardTest` | 2 | Admin overview metric calculations and empty-state handling |
| `StudentDashboardTest` | 2 | Student overview metric calculations and null/empty handling |
| `SwingAsyncTest` | 2 | Off-EDT execution, EDT callbacks, chained worker button disabling, error routing |
| `UiThemeTest` | 2 | Night/Morning hex palette tokens and live `MainFrame.toggleTheme()` |
| `MainFrameNavigationTest` | 1 | Student/Admin login navigation, theme preservation, and session cleanup on logout |
| `MainArgsTest` | 1 | `--console` argument detection |
| `PasswordUtilTest` | 1 | Salted PBKDF2 hashing and verification |

**Latest verified run:** `Tests run: 44, Failures: 0, Errors: 0, Skipped: 0` (`BUILD SUCCESS`).

---

## Known Limitations

- **No Event Deletion:** Events can be created, updated, searched, and capacity-managed, but deleting an event is not implemented in the service, DAO, or UI layers.
- **No Admin Password Reset or Self-Registration UI:** Admin provisioning uses `AdminService.ensureDefaultAdminExists()` or programmatic `AdminService.registerAdmin(...)`; there is no UI form to register additional admins or reset passwords.
- **No Connection Pooling:** `DatabaseConnection.getConnection()` opens a new `DriverManager` connection per DAO operation rather than using a connection pool (such as HikariCP), which is adequate for desktop use but not intended for high-concurrency server deployment.
- **Single Row per `(student_id, event_id)`:** Because `registrations` enforces `UNIQUE (student_id, event_id)`, re-registering after cancellation reactivates the existing row rather than inserting a separate historical audit record.
