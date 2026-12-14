# Task 1: Online Reservation System

A Java Swing-based train reservation application that allows users to register, log in, search available train journeys, book tickets, view reservations, and cancel bookings. Administrators can manage trains, classes, routes, stations, and train schedules.

## Project Overview

This project was developed as part of the **Oasis Infobyte Java Development Internship – Task 1**.

The application uses Java Swing for its graphical user interface, JDBC for database connectivity, and SQLite for persistent data storage.

The application follows a layered architecture that separates the user interface, business logic, database operations, and data models.

## Features

### User Features

- User registration and login.
- Password hashing and secure credential verification.
- Forgot password functionality.
- Browse and book train journeys.
- Select travel class, boarding station, and destination station.
- Book tickets for multiple passengers.
- Generate a unique PNR for each reservation.
- View booked tickets and reservation details.
- Cancel reservations using the application.

### Administrator Features

- Administrator account provisioning through environment variables.
- Manage trains and their initial class configurations.
- Manage train classes and physical seat capacities.
- Manage train routes and stations.
- Create and manage train schedules.
- Configure schedule classes.
- View reservations.

### Database and Validation

- SQLite database with 11 relational tables.
- Primary key and foreign key constraints.
- Database triggers for business-rule validation.
- Physical seat allocation and overlapping journey protection.
- Distance-based fare calculation.
- Transactional booking and train-class configuration operations.
- Database protection against invalid route, schedule, and reservation changes.

## Technology Stack

| Technology     | Purpose                                 |
| -------------- | --------------------------------------- |
| Java 21        | Application development                 |
| Java Swing     | Graphical user interface                |
| JDBC           | Database connectivity                   |
| SQLite         | Relational database                     |
| Maven          | Dependency and build management         |
| JUnit 5        | Unit and integration testing            |
| Mockito        | Mocking dependencies during tests       |
| Git and GitHub | Version control and source-code hosting |

## Project Architecture

The application follows a layered architecture:

```text
User Interface (Swing)
        |
        v
Service Layer
        |
        v
Repository Layer
        |
        v
Database Layer (JDBC)
        |
        v
SQLite Database
```

### Layer Responsibilities

- **UI Layer:** Displays application screens and handles user interactions.
- **Service Layer:** Implements business logic, validation, and transaction coordination.
- **Repository Layer:** Executes SQL queries and performs database operations.
- **Model Layer:** Represents application entities and their data.
- **Database Layer:** Manages database connections, schema creation, and database constraints.

## Project Folder Structure

```text
JavaDevelopment-Task1-OnlineReservationSystem/
|
+-- src/
|   |
|   +-- main/
|   |   |
|   |   +-- java/com/reservation/
|   |   |   |
|   |   |   +-- Main.java
|   |   |   +-- ResetAdminPassword.java
|   |   |   |
|   |   |   +-- constants/
|   |   |   |   +-- UserRole.java
|   |   |   |
|   |   |   +-- database/
|   |   |   |   +-- DatabaseConnection.java
|   |   |   |   +-- DatabaseSchema.java
|   |   |   |
|   |   |   +-- model/
|   |   |   |   +-- Application data models
|   |   |   |
|   |   |   +-- repository/
|   |   |   |   +-- Database access classes
|   |   |   |
|   |   |   +-- security/
|   |   |   |   +-- PasswordUtil.java
|   |   |   |
|   |   |   +-- service/
|   |   |   |   +-- Business logic classes
|   |   |   |
|   |   |   +-- ui/
|   |   |   |   +-- Java Swing screens
|   |   |   |
|   |   |   +-- util/
|   |   |       +-- ValidationUtil.java
|   |   |
|   |   +-- resources/
|   |       +-- application.properties
|   |
|   +-- test/
|       |
|       +-- java/com/reservation/
|       |   +-- database/
|       |   +-- repository/
|       |   +-- security/
|       |   +-- service/
|       |
|       +-- resources/
|           +-- application.properties
|
+-- database/
|   +-- reservation.db (generated at runtime)
|
+-- pom.xml
+-- README.md
```

### Important Packages

| Package      | Description                                                                               |
| ------------ | ----------------------------------------------------------------------------------------- |
| `constants`  | Contains application constants such as user roles.                                        |
| `database`   | Manages SQLite connections and database schema initialization.                            |
| `model`      | Contains models such as User, Train, Reservation, Station, and TrainSchedule.             |
| `repository` | Handles database queries and persistence operations.                                      |
| `security`   | Provides password hashing utilities.                                                      |
| `service`    | Contains business logic for authentication, reservations, trains, classes, and schedules. |
| `ui`         | Contains the Java Swing application screens.                                              |
| `util`       | Contains reusable input validation utilities.                                             |
| `src/test`   | Contains automated database, repository, security, and service tests.                     |

## Database

### Database Management System

The application uses **SQLite** as its relational database.

- Database engine: SQLite
- Connectivity: JDBC
- Database file: `database/reservation.db`
- Configuration file: `src/main/resources/application.properties`

SQLite does not require a separately running database server. The database is stored locally as a file.

### Database Configuration

The database URL is configured in `src/main/resources/application.properties`:

```properties
# Application database configuration
database.url=jdbc:sqlite:database/reservation.db
```

The database path is relative to the application's working directory.

### Database Initialization

Database initialization is handled automatically by the application.

When `Main.java` starts:

1. `DatabaseConnection` loads the database URL from `application.properties`.
2. JDBC establishes a connection to SQLite.
3. Foreign-key enforcement is enabled and verified for every connection.
4. `DatabaseSchema.createTables()` creates the database tables and triggers if they do not already exist.
5. `AdminProvisioningService` checks the administrator environment configuration.
6. The login screen is displayed.

**Manual creation of database tables is not required.**

### Database Tables

The application contains 11 tables:

| Table                          | Purpose                                                               |
| ------------------------------ | --------------------------------------------------------------------- |
| `Users`                        | Stores registered users and administrators.                           |
| `Trains`                       | Stores train numbers and train names.                                 |
| `Train_Classes`                | Stores available classes, seat capacities, and fare rates for trains. |
| `Train_Class_Seats`            | Stores individual physical seats for each train class.                |
| `Stations`                     | Stores station codes and names.                                       |
| `Train_Route_Stations`         | Defines the ordered stations and distances along each train route.    |
| `Train_Schedules`              | Stores outbound and return train journeys.                            |
| `Schedule_Stops`               | Stores scheduled station stops and arrival/departure times.           |
| `Reservations`                 | Stores ticket bookings, PNRs, journey details, and fare information.  |
| `Reservation_Passengers`       | Stores passenger details associated with reservations.                |
| `Reservation_Seat_Allocations` | Maps passengers to physical seats for their journey segments.         |

### Important Database Rules

- Each train has a unique train number.
- A train cannot have duplicate class types.
- Route stations have a defined sequence and increasing distances.
- Return schedules must reference a valid outbound journey.
- A return journey must start at least two hours after the outbound terminal arrival.
- A reservation must use a class belonging to its scheduled train.
- The physical seat count must match the configured class capacity.
- Seat allocations cannot overlap for the same seat and journey schedule.
- Reservation distance and fare are validated against the configured route and class fare.
- Route, class, and physical seat configurations are protected after schedules are created.
- Schedule stops are protected after reservations exist.

### Entity Relationship Diagram (ERD)

The following ERD represents the relationships between the 11 database tables.

```mermaid
erDiagram
    Users {
        INTEGER user_id PK
        TEXT full_name
        TEXT email UK
        TEXT phone
        TEXT password_hash
        TEXT role
    }

    Trains {
        INTEGER train_id PK
        TEXT train_number UK
        TEXT train_name
    }

    Train_Classes {
        INTEGER train_class_id PK
        INTEGER train_id FK
        TEXT class_type
        INTEGER total_seats
        INTEGER fare_per_km_paise
    }

    Train_Class_Seats {
        INTEGER train_class_seat_id PK
        INTEGER train_class_id FK
        TEXT seat_number
    }

    Stations {
        INTEGER station_id PK
        TEXT station_code UK
        TEXT station_name
    }

    Train_Route_Stations {
        INTEGER train_route_station_id PK
        INTEGER train_id FK
        INTEGER station_id FK
        INTEGER stop_sequence
        INTEGER distance_from_start_km
    }

    Train_Schedules {
        INTEGER schedule_id PK
        INTEGER train_id FK
        TEXT service_date
        TEXT direction
        TEXT departure_datetime
        INTEGER return_of_schedule_id FK
    }

    Schedule_Stops {
        INTEGER schedule_stop_id PK
        INTEGER schedule_id FK
        INTEGER station_id FK
        INTEGER stop_sequence
        TEXT arrival_datetime
        TEXT departure_datetime
    }

    Reservations {
        INTEGER reservation_id PK
        TEXT pnr UK
        INTEGER user_id FK
        INTEGER schedule_id FK
        INTEGER train_class_id FK
        INTEGER boarding_station_id FK
        INTEGER destination_station_id FK
        TEXT booking_date
        INTEGER passenger_count
        INTEGER distance_km
        INTEGER total_fare_paise
        TEXT status
    }

    Reservation_Passengers {
        INTEGER passenger_id PK
        INTEGER reservation_id FK
        TEXT passenger_name
        TEXT date_of_birth
        TEXT gender
    }

    Reservation_Seat_Allocations {
        INTEGER allocation_id PK
        INTEGER passenger_id FK
        INTEGER schedule_id FK
        INTEGER train_class_seat_id FK
        INTEGER boarding_sequence
        INTEGER destination_sequence
    }

    Users ||--o{ Reservations : makes

    Trains ||--o{ Train_Classes : offers
    Trains ||--o{ Train_Route_Stations : follows
    Trains ||--o{ Train_Schedules : operates

    Train_Classes ||--o{ Train_Class_Seats : contains
    Train_Classes ||--o{ Reservations : selected_for

    Stations ||--o{ Train_Route_Stations : appears_in_route
    Stations ||--o{ Schedule_Stops : appears_in_schedule
    Stations ||--o{ Reservations : boarding_station
    Stations ||--o{ Reservations : destination_station

    Train_Schedules ||--o{ Schedule_Stops : contains
    Train_Schedules ||--o{ Reservations : receives
    Train_Schedules ||--o{ Reservation_Seat_Allocations : uses
    Train_Schedules ||--o| Train_Schedules : has_return_schedule

    Reservations ||--o{ Reservation_Passengers : includes

    Reservation_Passengers ||--o{ Reservation_Seat_Allocations : receives
    Train_Class_Seats ||--o{ Reservation_Seat_Allocations : allocated_to
```

The ERD shows how users, trains, classes, routes, stations, schedules, reservations, passengers, and physical seat allocations are connected.

## Prerequisites

Install the following before running the project:

1. **JDK 21** or later compatible with Java release 21.
2. **Apache Maven 3.8+**.
3. Git (optional, for cloning the repository).

The SQLite JDBC dependency is managed through Maven. A separate SQLite server installation is not required.

## Installation and Setup

### 1. Clone the Repository

```cmd
git clone https://github.com/Harshith-endla/OIBSIP.git
```

### 2. Navigate to the Project Directory

```cmd
cd OIBSIP/JavaDevelopment-Task1-OnlineReservationSystem
```

### 3. Create the Database Directory

The application uses a relative SQLite database path. Create the parent directory if it does not already exist:

```cmd
mkdir database
```

If the directory already exists, you can skip this command.

### 4. Verify Database Configuration

Open:

`src/main/resources/application.properties`

Ensure it contains:

```properties
database.url=jdbc:sqlite:database/reservation.db
```

The application creates the database file and initializes its tables when it starts.

### 5. Configure the Administrator Account

Administrator provisioning is optional.

To create an administrator automatically, configure all four environment variables in Windows CMD before starting the application:

```cmd
set RESERVATION_ADMIN_NAME=Admin Name
set RESERVATION_ADMIN_EMAIL=admin@example.com
set RESERVATION_ADMIN_PHONE=9876543210
set RESERVATION_ADMIN_PASSWORD=YourStrongPassword
```

Replace the example values with your own details.

All four variables must be configured. If none are configured, administrator provisioning is skipped.

These commands apply to the current CMD session. Use a strong password and never commit real credentials to GitHub.

## Running the Application

From the project root directory, execute:

```cmd
mvn clean compile
```

To launch the application:

```cmd
mvn exec:java -Dexec.mainClass=com.reservation.Main
```

The application initializes the database and opens the login screen.

## Running Tests

Execute the following command from the project root:

```cmd
mvn clean test
```

The test suite covers:

- Database connection and schema initialization.
- Database constraints and business-rule validation.
- Repository operations.
- Password security.
- Administrator provisioning.
- Authentication.
- Train management.
- Train class and physical seat management.
- Train schedule management.

## Fare Calculation

The application uses distance-based fare calculation.

**Formula:**

```text
Total Fare (paise) =
Distance (km) × Fare per km (paise) × Passenger Count
```

Fare values are stored as integer paise to avoid floating-point precision problems.

## Security

- Passwords are stored as password hashes rather than plaintext.
- Password hashing uses PBKDF2WithHmacSHA256.
- Database queries use JDBC prepared statements.
- SQLite foreign-key enforcement is enabled on every database connection.
- Administrator credentials are supplied through environment variables rather than hardcoded into application source code.

## Author

**Harshith Varma**

- GitHub: [Harshith-endla](https://github.com/Harshith-endla)
- Repository: [OIBSIP](https://github.com/Harshith-endla/OIBSIP)

---

Developed as part of the **Oasis Infobyte Java Development Internship – Task 1**.
