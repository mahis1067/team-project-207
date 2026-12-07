# CurrenSee

A Java desktop application for managing shared expenses,
friendships, and personal balances.

Developed as a team software design project for CSC207
at the University of Toronto, Fall 2026.

## Project Overview

CurrenSee is designed to help users manage expenses
shared with friends. The application brings authentication,
friend management, expense tracking, balance summaries,
and notifications together in a single desktop interface.

The project applies Clean Architecture, SOLID principles,
object-oriented design, and automated testing to support
maintainable and extensible software development.

## Table of Contents

- [Features](#features)
- [User Stories and Responsibilities](#user-stories-and-responsibilities)
- [User Interface](#user-interface)
- [Technology Stack](#technology-stack)
- [Getting Started](#getting-started)
- [Database Configuration](#database-configuration)
- [Software Architecture](#software-architecture)
- [Design Principles and Patterns](#design-principles-and-patterns)
- [External Services and APIs](#external-services-and-apis)
- [Testing and Coverage](#testing-and-coverage)
- [Code Quality](#code-quality)
- [Contributing](#contributing)
- [Current Development Status](#current-development-status)

## Features

The application is being developed around the following
functional areas:

### Authentication

- Register a user account.
- Log in using account credentials.
- Log out and clear the active session.
- Retrieve stored user information through the refresh use case.
- Protect stored passwords using PBKDF2 password hashing.

### Friend Management

- Send friend requests.
- Accept incoming friend requests.
- Deny incoming friend requests.
- Persist friendship information in the database.

### Expense Management

- Create individual expenses.
- Update existing individual expenses.
- Remove individual expenses.
- Support shared expense workflows between friends.

### Notifications

- Represent friend request and expense-related notifications.
- Store and retrieve notification records.
- Present relevant information in a notification inbox.

### Dashboard

- Provide a central interface for account navigation.
- Present balance summaries and recent expenses as the
  dashboard integration is completed.

Some business rules are implemented independently of the
desktop interface. See [Current Development Status](#current-development-status)
for the distinction between implemented components and
fully integrated features.

## User Stories and Responsibilities

| User story / functional area | Primary responsibility | Tracking issue |
| --- | --- | --- |
| As a user, I want to register and log in securely. | @yuntian-ma | [#13](https://github.com/mahis1067/team-project-207/issues/13) |
| As a user, I want to send and respond to friend requests. | @mahis1067 | [#12](https://github.com/mahis1067/team-project-207/issues/12) |
| As a user, I want to create, update, and remove individual expenses. | @jaxisaway | [#11](https://github.com/mahis1067/team-project-207/issues/11) |
| As a user, I want to split expenses with friends. | @jaxisaway | [#41](https://github.com/mahis1067/team-project-207/issues/41) |
| As a user, I want to view my balances and recent expenses. | @laura-shehadi | [#34](https://github.com/mahis1067/team-project-207/issues/34) |
| As a user, I want to receive notifications about relevant activities. | @yuntian-ma | [#36](https://github.com/mahis1067/team-project-207/issues/36) |
| As a user, I want to view notifications in a dedicated interface. | @laura-shehadi | [#37](https://github.com/mahis1067/team-project-207/issues/37) |
| As a user, I want to handle and view expenses in different currencies. | @mahis1067 | [#40](https://github.com/mahis1067/team-project-207/issues/40) |

These assignments identify primary responsibilities.
Implementation, integration, testing, and code review
are collaborative team activities.

## User Interface

The application uses Java Swing and a card-based navigation
system to organize its desktop screens.

### Runtime Screenshots

The following screenshots were captured from the running
Java Swing application on November 30, 2026, using
Java 17 and main commit `d1171fc`.

| Login Screen | Sign Up Screen |
| --- | --- |
| ![Running login screen](docs/screenshots/login.png) | ![Running signup screen](docs/screenshots/signup.png) |

### Input Validation

The application displays validation errors when required
authentication fields are left empty.

| Login Validation | Sign Up Validation |
| --- | --- |
| ![Login validation](docs/screenshots/login-validation.png) | ![Signup validation](docs/screenshots/signup-validation.png) |

The runtime verification confirmed application startup,
navigation between the authentication screens, and
required-field validation.

Successful authentication against the live database was
not part of this verification.

### UI Design References

The following images are existing UI design references
stored in the repository. They illustrate intended interfaces
and should not be interpreted as evidence that every depicted
workflow is fully integrated.

| Login | Sign Up |
| --- | --- |
| ![Login UI](docs/ui/login.png) | ![Sign-up UI](docs/ui/signup.png) |

| Dashboard | Friends |
| --- | --- |
| ![Dashboard UI](docs/ui/dashboard.png) | ![Friends UI](docs/ui/friends.png) |

| Add Expense | Notifications |
| --- | --- |
| ![Add expense UI](docs/ui/add-expense.png) | ![Notifications UI](docs/ui/notifications.png) |

Additional UI design references are available in
[`docs/ui`](docs/ui).

## Technology Stack

| Technology | Purpose |
| --- | --- |
| Java 17 | Application implementation |
| Java Swing | Desktop graphical user interface |
| Maven | Build and dependency management |
| Supabase | Hosted database infrastructure |
| PostgreSQL | Persistent relational data storage |
| PostgreSQL JDBC 42.7.4 | Database connectivity |
| JUnit 5 | Automated testing |
| H2 | Database testing |
| Git and GitHub | Version control and collaboration |
| Checkstyle | Java code style verification |
| JaCoCo | Code coverage analysis |

## Getting Started

### Prerequisites

- JDK 17
- Apache Maven
- Git
- A graphical desktop environment
- Authorized access to the project's Supabase database

IntelliJ IDEA is recommended for development but is not
required to compile or run the application.

### Clone the Repository

```bash
git clone https://github.com/mahis1067/team-project-207.git
cd team-project-207
```

### Verify the Java Environment

```bash
java -version
mvn -version
```

Ensure Maven is running with JDK 17.

On macOS, if JDK 17 is installed:

```bash
export JAVA_HOME="$(/usr/libexec/java_home -v 17)"
export PATH="$JAVA_HOME/bin:$PATH"
```

### Build the Application

```bash
mvn clean compile
```

### Run the Application

Configure the database environment variables described
in the next section before using database-backed features.

In IntelliJ IDEA:

1. Open the repository as a Maven project.
2. Set the project SDK to Java 17.
3. Reload Maven dependencies.
4. Open `src/main/java/app/Main.java`.
5. Configure the database environment variables in the
   application run configuration.
6. Run `app.Main`.

Alternatively, launch the application from a graphical
desktop terminal using the Maven Exec Plugin:

```bash
mvn compile \
  org.codehaus.mojo:exec-maven-plugin:3.5.0:java \
  -Dexec.mainClass=app.Main
```

The application opens the login screen.

## Database Configuration

The application connects to Supabase PostgreSQL through
`PostgresDataSource` and the PostgreSQL JDBC driver.

Database-backed operations require the Supabase variables.
Non-USD currency conversions additionally require the API key.

| Environment variable | Description |
| --- | --- |
| `SUPABASE_DB_URL` | PostgreSQL JDBC connection URL |
| `SUPABASE_DB_USER` | Authorized database username |
| `SUPABASE_DB_PASSWORD` | Database password |
| `EXCHANGERATE_API_KEY` | ExchangeRate-API key used when a non-USD conversion is needed |

Example configuration for Bash or Zsh:

```bash
export SUPABASE_DB_URL='jdbc:postgresql://HOST:PORT/DATABASE'
export SUPABASE_DB_USER='YOUR_DATABASE_USER'
export SUPABASE_DB_PASSWORD='YOUR_DATABASE_PASSWORD'
export EXCHANGERATE_API_KEY='YOUR_EXCHANGERATE_API_KEY'
```

Replace the placeholders with the authorized connection
details provided by the project team.

<!-- coderabbit-ai-generated:v1 -->

<!-- coderabbit-ai-generated-section:v1:d7d6e5a2406846ab8e30dc869e7be2cf4936bc5b4648eaea31662baab0182a13 -->

The database schema is stored in
[`src/frameworks_and_drivers/database/schema.sql`](src/frameworks_and_drivers/database/schema.sql).
Apply the schema to existing databases before running the updated app. It adds
`users.currency` (existing accounts default to USD) and `expenses.amount_is_owed`.
The expense column lets the app read older allocations using the existing
balance rules while storing new and edited amounts as the amount owed.

<!-- /coderabbit-ai-generated:v1 -->

On Windows PowerShell, configure the API key for the current terminal with:

```powershell
$env:EXCHANGERATE_API_KEY = 'YOUR_EXCHANGERATE_API_KEY'
```

Do not execute schema initialization or destructive database
operations against a shared database without coordinating
with the team.

### Credential Management

- Never commit database credentials to Git.
- Do not include passwords in screenshots or documentation.
- Use environment variables or local IDE run configurations.
- Use authorized test accounts when verifying database
  functionality.

The application stores password hashes rather than
plaintext passwords.

## Software Architecture

The application follows the four-layer structure of
Clean Architecture.

```mermaid
flowchart TB
    FD["Frameworks and Drivers"]
    IA["Interface Adapters"]
    AB["Application Business Rules"]
    EN["Entities"]

    FD --> IA
    IA --> AB
    AB --> EN
```

The arrows illustrate the intended inward direction
of source-code dependencies.

| Layer | Responsibility | Examples |
| --- | --- | --- |
| Entities | Core domain objects and domain behavior | User, Friendship, Expense, Notification |
| Application Business Rules | Application-specific use cases | LoginInteractor, SignUpInteractor, AddIndExpenseInteractor |
| Interface Adapters | Convert input and output between the application and its interfaces | Controllers, Presenters, ViewModels |
| Frameworks and Drivers | External technologies and application infrastructure | Swing Views, PostgreSQL, AppBuilder |

### Use Case Execution

The following diagram illustrates a typical use case flow.
The arrows represent interactions at runtime rather than
source-code dependency directions.

```mermaid
flowchart LR
    V["View"] --> C["Controller"]
    C --> IB["Input Boundary"]
    IB --> I["Interactor"]
    I --> OB["Output Boundary"]
    OB --> P["Presenter"]
    P --> VM["ViewModel"]
    VM --> V
    I --> DAI["Data Access Interface"]
    DAO["Data Access Implementation"] -. implements .-> DAI
    DAO --> DB["PostgreSQL"]
```

Interactors communicate with persistence through data access
interfaces rather than depending directly on SQL
implementation details.

### Repository Structure

```text
team-project-207/
├── docs/
│   ├── ui/
│   ├── TeamContract.md
│   ├── branch-protection.md
│   └── contributing_reviewing.md
├── src/
│   ├── application_business_rules/
│   │   └── java/
│   │       └── app_business_rules/
│   ├── enterprise_business_rules/
│   │   └── java/
│   │       └── entities/
│   ├── frameworks_and_drivers/
│   │   ├── database/
│   │   │   └── schema.sql
│   │   └── java/
│   │       ├── app/
│   │       ├── frameworks_and_drivers/
│   │       └── superbase/
│   ├── interface_adapters/
│   │   └── java/
│   │       └── interface_adapters/
│   ├── main/
│   │   ├── java/
│   │   └── resources/
│   └── test/
│       └── java/
├── pom.xml
└── README.md
```

Production source roots are grouped by Clean Architecture
layer. Application business rules use the consolidated
`app_business_rules` package namespace.

## Design Principles and Patterns

### Single Responsibility Principle

Controllers, interactors, presenters, and views have
distinct responsibilities for input handling, business
logic, output preparation, and rendering.

### Dependency Inversion Principle

Use cases depend on abstractions such as data access
interfaces and output boundaries. Concrete implementations
are supplied through dependency injection.

### Factory Pattern

Factories such as `UserFactory`, `FriendshipFactory`,
`ExpenseFactory`, and `NotificationFactory` centralize
the construction of domain objects.

### Observer Pattern

Property change listeners allow view models to communicate
state changes to interested views.

### Builder Pattern and Dependency Injection

`AppBuilder` assembles views and connects application
components. It acts as the composition root for the
desktop application.

These design choices support modularity, testability,
and separation of concerns.

## External Services and APIs

### Supabase PostgreSQL

Supabase provides the hosted PostgreSQL database used
for persistent application data, including users,
friendships, expenses, and notification records.

The application currently accesses the database using
PostgreSQL JDBC.

- Supabase: https://supabase.com/
- PostgreSQL JDBC: https://jdbc.postgresql.org/

The separate REST API integration and its end-to-end
behavior are tracked in
[Issue #40](https://github.com/mahis1067/team-project-207/issues/40).

JDBC database connectivity should not be confused with
a completed REST API integration.

### ExchangeRate-API

New accounts choose a preferred currency from the currencies supported by
ExchangeRate-API. Expense amounts are entered in the payer's preferred
currency and converted to USD before they are stored. USD-based amounts can
be converted to a user's preferred currency for display. The API key must be
available as `EXCHANGERATE_API_KEY`; USD-only operations do not require a key.
Rates are cached until the API's published next-update time.

## Testing and Coverage

The project uses JUnit 5 for automated testing.

### Verified Baseline

The following results were recorded on November 30, 2026,
using Java 17 and main commit `d1171fc`.

| Metric | Result |
| --- | ---: |
| Total tests | 204 |
| Passed | 199 |
| Failures | 0 |
| Errors | 0 |
| Skipped live database tests | 5 |

The Maven build and JaCoCo report generation completed
successfully.

These results represent a historical verification baseline,
not the continuously updated status of subsequent commits.

Test suites cover areas including:

- Domain entities and factories.
- Authentication and password hashing.
- Friend request interactors.
- Individual expense interactors.
- Data access implementations.
- Controllers and presenters.
- Swing GUI interactions.
- Session and navigation behavior.

### Run the Test Suite

```bash
mvn clean test -Djava.awt.headless=true
```

The live `SupabaseDaoTest` suite is skipped when the
required database environment variables are absent.
When configured, these tests create persistent test users
and related database records.

By default, created test users are retained. Run the live
suite only against an authorized test database or with
explicit team approval.

To run this suite and request cleanup of users created
during that test run:

```bash
mvn -Dtest=SupabaseDaoTest -DdeleteTestUsers=y test
```

The cleanup option deletes the users recorded by that
test run and may cascade to related database records.
It is not a general database cleanup command.

### Generate a Coverage Report

```bash
mvn clean \
  org.jacoco:jacoco-maven-plugin:0.8.12:prepare-agent \
  test \
  org.jacoco:jacoco-maven-plugin:0.8.12:report \
  -Djava.awt.headless=true
```

Open the generated report at:

```text
target/site/jacoco/index.html
```

The project targets 100% line coverage for the Entity
and Application Business Rules layers.

Coverage must be verified against the final integrated
version of the application.

## Code Quality

The team follows the Google Java Style Guide and the
CSC207 code style and documentation requirements.

Code quality practices include:

- Consistent Java formatting.
- Descriptive naming.
- JavaDoc for public contracts.
- Separation of responsibilities.
- Automated tests for business behavior.
- Peer review through pull requests.

Checkstyle verification should use the configuration
specified in the CSC207 course notes.

References:

- [Google Java Style Guide](https://google.github.io/styleguide/javaguide.html)
- [Checkstyle](https://checkstyle.org/)
- [JaCoCo](https://www.jacoco.org/jacoco/)

## Contributing

Team members should coordinate work through assigned
GitHub issues, develop changes in dedicated branches,
write or update relevant tests, and submit pull requests
for peer review before merging into `main`.

Consult the assigned teammate or the group before modifying
another member's assigned work. Disclose AI-assisted
contributions in accordance with the Team Contract.

Before submitting a pull request:

1. Confirm that the branch contains the latest relevant
   changes from `main`.
2. Compile the application and run the test suite.
3. Check applicable code style and coverage requirements.
4. Document behavior changes and remaining limitations.
5. Ensure no credentials or generated build files are
   included in the commit.
6. Request a teammate review.

Additional team documentation:

- [Team Contract](docs/TeamContract.md)
- [Branch Protection](docs/branch-protection.md)
- [Contributing and Reviewing](docs/contributing_reviewing.md)

## Current Development Status

The following table records the integration status during
the final development phase as of November 30, 2026.

| Feature | Integration status |
| --- | --- |
| Signup, login, and logout | Connected to the desktop application |
| User refresh | Connected to the authentication flow |
| Friend requests | Business rules implemented; application integration pending |
| Individual expenses | Business rules implemented; application integration pending |
| Notification entities | Implemented and merged |
| Notification inbox integration | Under review in [PR #47](https://github.com/mahis1067/team-project-207/pull/47) |
| Dashboard calculations | In development |
| Multi-participant expense splitting | In development |
| REST API and final integration | Pending final verification |
| Package consolidation | Under review in [PR #45](https://github.com/mahis1067/team-project-207/pull/45) |

This status table should be updated as the remaining
features are merged and verified.

## Contributors

- [@mahis1067](https://github.com/mahis1067)
- [@jaxisaway](https://github.com/jaxisaway)
- [@laura-shehadi](https://github.com/laura-shehadi)
- [@yuntian-ma](https://github.com/yuntian-ma)

Developed for CSC207: Software Design,
University of Toronto, Fall 2026.
