# LifeGrid

**One connected space for your everyday life.**

LifeGrid is a personal diary and life-management web application designed to bring everyday planning, organization, and personal growth together in one place.

From managing daily tasks and building habits to tracking finances, setting goals, organizing events, and maintaining personal reflections, LifeGrid provides a connected space to manage different aspects of everyday life.

The application includes a dedicated public landing page that introduces LifeGrid to visitors, alongside a feature-rich authenticated workspace for managing personal activities and information.

Built with Java, Spring Boot, MySQL, and Vanilla JavaScript, LifeGrid combines a structured backend with a lightweight, responsive frontend served directly through Spring Boot.

## Features

### Public Landing Page
- Dedicated public-facing landing page introducing LifeGrid and its purpose.
- Overview of the application's core capabilities and everyday use cases.
- Responsive layout designed for desktop and mobile devices.
- Separate landing page styling and JavaScript assets.
- Public access to the landing page without requiring authentication.

### Personal Dashboard — My Day
- Date-based dashboard bringing daily tasks, habits, finances, events, mood, notes, and reflections together.
- A centralized overview of everyday activities.

### Task Management
- Create, update, delete, and reschedule tasks.
- Set priorities and track task status.
- Filter tasks and monitor progress through different views.

### Habit Tracking
- Create and schedule personal habits.
- Set measurable targets.
- Monitor daily completion and track streaks.
- View habit history and progress.

### Expenses & Income
- Record and manage financial transactions.
- Organize transactions using categories.
- View daily and monthly financial summaries.
- Filter expenses and income.

### Budget & Savings
- Create monthly and category-wise budgets.
- Monitor spending against budget limits.
- Create savings goals and track progress.

### Goals & Calendar
- Set personal goals and organize milestones.
- Manage events, deadlines, and scheduled activities.
- View weekly and monthly schedules through an integrated calendar.

### Notes & Journal
- Create and organize searchable notes.
- Maintain date-wise personal journal entries.
- Record daily reflections and mood.

### Analytics
- Visualize productivity trends.
- Monitor habit completion and consistency.
- View monthly financial insights.

### Authentication & Settings
- User registration and login.
- BCrypt password hashing.
- Session-based authentication.
- Profile and password management.
- Theme preferences.
- Account deletion.

## Technology Stack

| Layer | Technologies |
|---|---|
| Language | Java 21 |
| Backend | Spring Boot 3.3.5 |
| Backend Modules | Spring Web, Spring Data JPA, Spring Security, Validation |
| ORM | Hibernate |
| Database | MySQL 8 |
| Database Migration | Flyway |
| Frontend | HTML5, CSS3, Vanilla JavaScript |
| JavaScript | ES Modules |
| Charts | Chart.js |
| Build Tool | Maven |
| IDE | IntelliJ IDEA |

**Frontend architecture:** Both the public landing page and authenticated application frontend are served through Spring Boot's static resources. No separate frontend server or Node.js setup is required.

**External resources:** Chart.js and Google Fonts are loaded through CDNs and require an internet connection.

## Architecture

LifeGrid follows a layered architecture that separates request handling, business logic, data access, and persistence.

### Backend Structure

```text
src/main/java/com/lifegrid/
├── config/
│   ├── LandingSecurityConfig.java
│   └── Application configuration
├── controller/
│   ├── LandingController.java
│   ├── AuthController.java
│   ├── TaskController.java
│   ├── HabitController.java
│   ├── FinanceController.java
│   ├── BudgetController.java
│   ├── GoalController.java
│   ├── CalendarController.java
│   ├── DiaryController.java
│   ├── JournalController.java
│   ├── NoteController.java
│   ├── SavingsController.java
│   ├── SettingsController.java
│   └── AnalyticsController.java
├── service/
│   └── calc/
├── repository/
├── entity/
├── dto/
├── exception/
├── security/
└── validation/
```

### Frontend Structure

```text
src/main/resources/static/
├── landing.html
├── index.html
├── login.html
├── landing/
│   ├── landing.css
│   └── landing.js
├── css/
└── js/
    ├── api/
    ├── ui/
    ├── forms/
    └── pages/
```

### Database & Testing

```text
src/main/resources/
└── db/
    └── migration/
        └── V1__init_schema.sql

src/test/java/
```

### Application Entry Flow

- `/` serves the public LifeGrid landing page.
- `/login` provides the existing authentication interface.
- Registration and login lead users into the authenticated application.
- Existing dashboard pages and API endpoints retain their authentication requirements.
- Landing page assets are maintained separately from the authenticated application's frontend assets.

The landing page is implemented through `LandingController` and `LandingSecurityConfig`, keeping the public entry experience separate from the existing application functionality.

## Getting Started

### Prerequisites

- JDK 21
- Maven 3.9+
- MySQL 8.x
- IntelliJ IDEA (optional)

### 1. Clone the Repository

```bash
git clone https://github.com/siddhi-chaudhary/LifeGrid.git
cd LifeGrid
```

### 2. Create the Database

Start your MySQL server and execute:

```sql
CREATE DATABASE life_grid
CHARACTER SET utf8mb4
COLLATE utf8mb4_unicode_ci;
```

The configured JDBC URL also supports automatic database creation through `createDatabaseIfNotExist=true`.

### 3. Configure Database Credentials

Copy `application-local.yml.example` to `application-local.yml` in the project root (the directory containing `pom.xml`).

Update the MySQL credentials:

```yaml
spring:
  datasource:
    username: root
    password: your_mysql_password
```

Replace the placeholder with your local MySQL password.

**Important:** `application-local.yml` is Git-ignored. Never commit personal credentials to the repository.

Default database connection settings:

| Setting | Default |
|---|---|
| Host | localhost |
| Port | 3306 |
| Database | life_grid |
| Username | root |
| Application Port | 8080 |

The host, port, database name, and server port can be overridden using `DB_HOST`, `DB_PORT`, `DB_NAME`, and `SERVER_PORT` environment variables.

### 4. Run the Application

**Using IntelliJ IDEA:**

1. Open the project folder containing `pom.xml`.
2. Import it as a Maven project.
3. Set the Project SDK to JDK 21.
4. Allow Maven to download dependencies.
5. Run `com.lifegrid.LifeGridApplication`.

**Using the terminal:**

Start the application:

```bash
mvn spring-boot:run
```

Build the application:

```bash
mvn clean package
```

Run the generated JAR:

```bash
java -jar target/life-grid-1.0.0.jar
```

### 5. Open the Application

Visit:

```text
http://localhost:8080
```

The public landing page introduces LifeGrid. From there, visitors can navigate to the existing authentication experience and create an account to access the application.

## Database & Migrations

- MySQL is used for persistent application data.
- Flyway manages database schema migrations.
- Migration scripts are stored in `src/main/resources/db/migration/`.
- The initial schema is defined in `V1__init_schema.sql`.
- Hibernate uses `ddl-auto: none`; schema changes are managed by Flyway rather than automatic DDL.

## Security

- Passwords are hashed using BCrypt.
- Authentication is session-based.
- Session cookies use HttpOnly and SameSite=Lax settings.
- CSRF protection is enabled for state-changing requests.
- The frontend sends the CSRF token through the `X-XSRF-TOKEN` request header.
- User-specific database queries are scoped by the authenticated user's ID.
- Records belonging to other users are not exposed through the application's API.
- The public landing page is accessible without authentication.
- Landing page access is configured separately while preserving the existing authentication and application security requirements.

## API Overview

All API endpoints are under `/api` and exchange JSON. Registration and login are public; other endpoints require authentication.

| Module | Main API Routes |
|---|---|
| Auth | `/auth/register`, `/auth/login`, `/auth/logout`, `/auth/me` |
| Settings | `/settings/profile`, `/settings/preferences`, `/settings/password`, `/settings/account` |
| Diary | `/diary/{date}` |
| Tasks | `/tasks`, `/tasks/stats`, `/tasks/{id}` |
| Habits | `/habits`, `/habits/daily`, `/habits/grid`, `/habits/{id}/history` |
| Finance | `/finance/meta`, `/finance/summary`, `/finance/transactions`, `/finance/expenses`, `/finance/incomes` |
| Budget | `/budgets`, `/budgets/copy-previous`, `/budgets/{id}` |
| Savings | `/savings-goals`, `/savings-goals/{id}` |
| Goals | `/goals`, `/goals/{id}`, `/goals/{id}/milestones` |
| Calendar | `/calendar`, `/events` |
| Notes | `/notes`, `/notes/{id}` |
| Journal | `/journal`, `/journal/{date}` |
| Analytics | `/analytics` |

**API notes:**

- Mutating requests require an authenticated session and the `X-XSRF-TOKEN` header.
- Postman requests must include the session cookie and the corresponding CSRF token.
- Dates use `yyyy-MM-dd`; months use `yyyy-MM`.

## Key Design Decisions

- Tasks are stored once with their actual planned dates rather than duplicated across daily views.
- Unfinished tasks remain on their original planned date until they are rescheduled.
- Habit completions are stored separately in `habit_logs`.
- Habit streaks and completion percentages are calculated using schedules and completion records.
- Goal progress is based on completed milestones.
- Monetary values use Java `BigDecimal` and database `DECIMAL(12,2)` for precision.
- Flyway manages database schema changes to maintain consistent database versions.
- The frontend is served directly by Spring Boot, avoiding the need for a separate frontend server.
- The public landing page is kept separate from the authenticated application interface.

---

**LifeGrid — Plan your day. Build your habits. Manage your life.**