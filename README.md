# LifeGrid

**One connected space for your everyday life.**

LifeGrid is a personal diary and life-management web application
designed to bring everyday planning and organization together.

It helps users manage their tasks, habits, finances, goals,
calendar events, notes, and daily reflections in one place.

Built with Java, Spring Boot, MySQL, and Vanilla JavaScript,
LifeGrid combines a structured backend with a lightweight,
responsive frontend served directly through Spring Boot.

---

## Features

### My Day
- Date-based personal dashboard for daily planning.
- View planned, completed, and pending tasks.
- Track scheduled habits and daily progress.
- View daily income, expenses, and events.
- Add mood, highlights, notes, and daily reflections.
- Navigate dates using previous, next, date picker, and Today.

### Task Management
- Create, edit, delete, complete, and reschedule tasks.
- Manage task dates, priorities, statuses, and categories.
- Filter and search tasks.
- Today, Upcoming, Overdue, and All views.
- Task statistics and progress tracking.

### Habit Tracking
- Create daily habits or schedule selected weekdays.
- Set optional measurable targets.
- Daily checklists, weekly grids, and monthly calendars.
- Completion percentages and habit history.
- Current and longest streak tracking.
- Rest days are excluded from missed-day calculations.

### Expenses & Income
- Manage income and expense transactions.
- Daily and monthly transaction views.
- Category and type-based filtering.
- Search transactions.
- Monthly income, expenses, and remaining balance.
- Top spending category.
- Default currency: Indian Rupee (INR).

### Budget & Savings
- Monthly and category-wise budgets.
- Budget usage indicators at 75%, 100%, and beyond.
- Copy the previous month's budget.
- Create savings goals and update saved amounts.

### Goals & Calendar
- Create goals with milestones.
- Track progress through completed milestones.
- Monthly and weekly calendar views.
- View events, planned tasks, goal deadlines, and bills.
- Open a daily diary by selecting a calendar date.

### Notes & Journal
- Create, edit, delete, and search notes.
- Organize notes using categories.
- Maintain one journal entry per date.
- Daily journal entries are shared with My Day.

### Analytics
- Monthly productivity insights.
- Habit completion analytics.
- Financial summaries based on stored records.

### Authentication & Settings
- User registration, login, and logout.
- BCrypt password hashing and session-based authentication.
- Profile management and password changes.
- Light and dark themes.
- Currency preferences and account deletion.

---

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

**Frontend:** Served from Spring Boot's `static` resources.
No separate frontend server or Node.js setup is required.

**External resources:** Chart.js and Google Fonts are loaded
through CDNs and require an internet connection.

---

## Architecture

LifeGrid follows a layered architecture that separates
API handling, business logic, data access, and persistence.

```text
src/main/java/com/lifegrid/
├── config/       # Application configuration
├── controller/  # REST API endpoints
├── service/     # Business logic
│   └── calc/    # Calculation utilities
├── repository/  # Spring Data repositories
├── entity/      # JPA entities
├── dto/         # Request and response objects
├── exception/   # Exception handling
├── security/    # Authentication and CSRF
└── validation/  # Custom validation

src/main/resources/
├── db/migration/  # Flyway SQL migrations
└── static/
    ├── index.html
    ├── login.html
    ├── css/
    └── js/
        ├── api/
        ├── ui/
        ├── forms/
        └── pages/

src/test/java/     # Unit tests
```

---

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

The configured JDBC URL also supports automatic database
creation through `createDatabaseIfNotExist=true`.

### 3. Configure Database Credentials

Copy `application-local.yml.example` to
`application-local.yml` in the project root
(the directory containing `pom.xml`).

Update the MySQL credentials:

```yaml
spring:
  datasource:
    username: root
    password: your_mysql_password
```

Replace the placeholder with your local MySQL password.

**Important:** `application-local.yml` is Git-ignored.
Never commit personal credentials to the repository.

Default database connection settings:

| Setting | Default |
|---|---|
| Host | localhost |
| Port | 3306 |
| Database | life_grid |
| Username | root |
| Application Port | 8080 |

The host, port, database name, and server port can be
overridden using `DB_HOST`, `DB_PORT`, `DB_NAME`,
and `SERVER_PORT` environment variables.

### 4. Run the Application

**Using IntelliJ IDEA:**

1. Open the project folder containing `pom.xml`.
2. Import it as a Maven project.
3. Set the Project SDK to JDK 21.
4. Allow Maven to download dependencies.
5. Run `com.lifegrid.LifeGridApplication`.

**Using the terminal:**

```bash
mvn spring-boot:run
```

To build the application:

```bash
mvn clean package
```

To run the generated JAR:

```bash
java -jar target/life-grid-1.0.0.jar
```

### 5. Open the Application

Visit:

**http://localhost:8080**

Create an account to start using LifeGrid.

---

## Database & Migrations

- MySQL is used for persistent application data.
- Flyway manages database schema migrations.
- Migration scripts are stored in
  `src/main/resources/db/migration/`.
- The initial schema is defined in `V1__init_schema.sql`.
- Hibernate uses `ddl-auto: none`; schema changes
  are managed by Flyway rather than automatic DDL.

---

## Security

- Passwords are hashed using BCrypt.
- Authentication is session-based.
- Session cookies use HttpOnly and SameSite=Lax settings.
- CSRF protection is enabled for state-changing requests.
- The frontend sends the CSRF token through
  the `X-XSRF-TOKEN` request header.
- User-specific database queries are scoped by the
  authenticated user's ID.
- Records belonging to other users are not exposed
  through the application's API.

---

## API Overview

All API endpoints are under `/api` and exchange JSON.
Registration and login are public; other endpoints
require authentication.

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
- Mutating requests require an authenticated session
  and the `X-XSRF-TOKEN` header.
- Postman requests must include the session cookie
  and the corresponding CSRF token.
- Dates use `yyyy-MM-dd`; months use `yyyy-MM`.

---

## Key Design Decisions

- Tasks are stored once with their actual planned dates,
  rather than duplicated across daily views.
- Unfinished tasks remain on their original planned date
  until they are rescheduled.
- Habit completions are stored separately in `habit_logs`.
- Habit streaks and completion percentages are calculated
  using schedules and completion records.
- Goal progress is based on completed milestones.
- Monetary values use Java `BigDecimal` and
  database `DECIMAL(12,2)` for precision.
- Daily journal entries are shared with the My Day diary.

---

**LifeGrid — Plan your day. Build your habits. Manage your life.**
