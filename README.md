# FirstClub Membership Program Backend

Java + Spring Boot + MySQL backend for a tiered membership system.

## Features

- Membership Plans (Monthly, Quarterly, Yearly) with different pricing and durations
- Tiered Benefits system (Silver, Gold, Platinum) with progressively better perks
- Automatic tier upgrades based on user activity (orders + spend) in a rolling 30-day window
- Manual plan and tier change support for admins/demo use
- Purchase recording that updates metrics and triggers real-time tier evaluation
- Full audit logging for all major actions (subscribe, cancel, tier changes, purchases)
- Runtime configuration management — update entire benefits and tier assignments via a single API
- Clean architecture with proper JPA relationships

## Design Decisions & Thought Process

### Why Introduce Tiers?
Tiers were added to create a sense of progression and reward loyal customers. Instead of giving everyone the same benefits, we wanted higher engagement (more orders + higher spend) to unlock better perks. This is a common pattern in loyalty and subscription programs.

### How Tier Progression Was Implemented
- **Criteria**: A combination of number of orders and total order value.
- **Evaluation Window**: We chose a **rolling 30-day window** instead of a calendar month. This avoids complexity around month boundaries, leap years, and users who join mid-month.
- **Qualification Logic**: A user qualifies for a tier if they meet **either** the order count or the spend threshold (OR condition). This makes the system more forgiving and user-friendly.
- **Evaluation Triggers**:
  - Real-time: On every purchase (via `record-purchase`).
  - Scheduled: Daily job as a safety net (in case of missed evaluations).
- **Manual Control**: We added endpoints to manually change tiers (with a `force` flag for non-adjacent jumps) because this is useful for demos, testing, and admin use cases.

### Data Modeling Choices
- `UserMetrics` is a separate entity from `UserMembership`. This allows us to track purchase behavior independently of the user's active subscription status.
- We use proper JPA relationships (`@ManyToOne`) instead of raw IDs for better maintainability and type safety.
- Benefits are stored in a separate table and linked via a many-to-many relationship with tiers, making it easy to reassign perks.

### Concurrency & Safety
Since multiple purchases can happen around the same time, we use pessimistic locking (`@Lock`) on the critical path during `record-purchase` to prevent race conditions when updating metrics and evaluating tiers.

### Configuration Management
Instead of hardcoding benefits and tier assignments, we built a single powerful endpoint (`POST /configurations/benefits`) that allows replacing the entire configuration at runtime. This makes the system much more flexible and demo-friendly.

### Audit Logging
Every important action (subscribe, cancel, tier change, purchase, configuration update) is logged. This provides traceability, which is especially useful during demos and debugging.

---

## Tech Stack

- Java 17+
- Spring Boot 3.3
- MySQL 8.4
- Spring Data JPA
- OpenAPI / Swagger

## How to Run

### Prerequisites
- Java 17+
- Maven (or use the included Maven wrapper)
- MySQL 8.4 installed and running locally

### 1. Create Database and User (Optional but Recommended)

You can use your existing MySQL user (including `root`) if you prefer.

However, it is **recommended** to create a dedicated user for the application:

```sql
CREATE DATABASE IF NOT EXISTS firstclub_membership
  DEFAULT CHARACTER SET utf8mb4
  DEFAULT COLLATE utf8mb4_unicode_ci;

CREATE USER IF NOT EXISTS 'firstclub'@'localhost' IDENTIFIED BY 'firstclubpass';
GRANT ALL PRIVILEGES ON firstclub_membership.* TO 'firstclub'@'localhost';
FLUSH PRIVILEGES;
```

or Update your `application.yml` with your username and password:

```yaml
spring:
  datasource:
    username: ${DB_USERNAME:root}
    password: ${DB_PASSWORD:}
```

### 2. Run the Application

```bash
mvn clean spring-boot:run
```

Or using Maven Wrapper:

```bash
# Windows
.\mvnw.cmd clean spring-boot:run

# Linux / macOS
./mvnw clean spring-boot:run
```

### 3. Access Swagger UI

Open: [http://localhost:8080/swagger-ui.html](http://localhost:8080/swagger-ui.html)

---

## Key APIs

| Method | Endpoint                                      | Description                                      |
|--------|-----------------------------------------------|--------------------------------------------------|
| GET    | `/api/v1/plans`                               | Get all active membership plans                  |
| GET    | `/api/v1/tiers`                               | Get all tiers with their assigned benefits       |
| POST   | `/api/v1/users/{userId}/subscribe`            | Subscribe a user to a plan                       |
| POST   | `/api/v1/users/{userId}/record-purchase`      | Record a purchase (updates metrics + may upgrade tier) |
| POST   | `/api/v1/users/{userId}/change-membership`    | Manually change user's plan and/or tier          |
| POST   | `/api/v1/users/{userId}/change-tier`          | Manually change only the user's tier             |
| GET    | `/api/v1/users/{userId}/membership`           | Get current membership status of a user          |
| GET    | `/api/v1/users/{userId}/audit-logs`           | View audit history for a user (with optional action filter) |
| GET    | `/api/v1/configurations/benefits`             | Get current full benefits + tier configuration   |
| POST   | `/api/v1/configurations/benefits`             | Apply / replace entire benefits and tier configuration in one call |
| PUT    | `/api/v1/configurations/benefits`             | Same as POST (idempotent)                        |

---

## Notes

- Tier evaluation uses a **rolling 30-day window** (not a calendar month).
- Schedulers are enabled via `@EnableScheduling`.
- The application is intentionally kept simple for easy demo and interview use.

---