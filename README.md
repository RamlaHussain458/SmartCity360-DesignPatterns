# SmartCity360

A smart-city management platform that applies five GoF design patterns, each to the problem it fits best.
Spring Boot 3 (Java 17) REST backend with Spring Data JPA and **MySQL**, plain HTML/CSS/JavaScript front end served by the same application.

| Part | Problem | Pattern | Package |
|---|---|---|---|
| A | Add encryption, authentication and compression to meter data streams | Decorator | `decorator` |
| B | City, district, street and building hierarchy | Composite | `composite` |
| C | Escalate complaints by severity | Chain of Responsibility | `chain` |
| D | Thousands of identical street lights with minimal memory | Flyweight | `flyweight` |
| E | Interpret city policies written in a small rule language | Interpreter | `interpreter` |

## Project structure

Code is organised by feature, and inside each feature by layer:

- `pattern/` – the design-pattern classes (no framework code)
- `web/` – REST controllers
- `service/` – use cases and transactions
- `persistence/` – JPA entities and repositories

Shared packages: `security`, `users`, `audit`, `dashboard`, `common`, `bootstrap`.
The front end is in `src/main/resources/static` (one script per page).

## Requirements

- JDK 17 or newer
- Maven 3.8 or newer
- MySQL 8 running on `localhost:3306`, with user `root` and password `smartcity`
  (or set the variables in the settings table below).

You do **not** need to create the database or any tables. The application creates the `smartcity360` database, the tables, the starter accounts and sample data on first start.

## Run it

```bash
mvn spring-boot:run     # then open http://localhost:8080
mvn test                # 17 unit tests for the five patterns and audit labels (no database needed)
```

Using IntelliJ IDEA: open the folder containing `pom.xml`, let Maven import, set the SDK to JDK 17+, and run `SmartCity360Application`.

## Starter accounts

Created on first start against an empty database. All use the password `Demo@360` (change it in the sidebar, or on the Users page).

| Username | Role | Can do |
|---|---|---|
| `staff` | Local Staff | View everything, submit complaints, try policy rules, switch single lamps |
| `supervisor` | Supervisor | Also shut down and restore power, switch many lamps, manage meters |
| `manager` | City Manager | Everything, including users, zone structure, escalation path, policies and the audit log |

## Settings

Environment variables; defaults are in `application.properties`.

| Variable | Default | Purpose |
|---|---|---|
| `DB_URL` | `jdbc:mysql://localhost:3306/smartcity360?createDatabaseIfNotExist=true...` | JDBC connection string |
| `DB_USER` | `root` | MySQL user |
| `DB_PASSWORD` | `smartcity` | MySQL password |
| `SEED_DATA` | `true` | `false` starts with empty tables (starter accounts are still created) |
| `SMARTCITY_STREAM_SECRET` | `change-me-in-production` | Key for the encryption and signing layers |
| `DEMO_PASSWORD` | `Demo@360` | Starter password, used on first start only |
| `SESSION_COOKIE_SECURE` | `false` | Set to `true` when served over HTTPS |

Example with a different MySQL password:
`DB_PASSWORD=mypassword mvn spring-boot:run`
(PowerShell: `$env:DB_PASSWORD="mypassword"; mvn spring-boot:run`)

## Troubleshooting

| Problem | Fix |
|---|---|
| Access denied for user | Set `DB_PASSWORD` to your MySQL root password |
| Connection refused | Start the MySQL service (port 3306) |
| Port 8080 in use | Start with `--server.port=8081` |
| Want a clean start | `DROP DATABASE smartcity360;` and run again |

See the project report for the design, class diagrams, security model and API summary.