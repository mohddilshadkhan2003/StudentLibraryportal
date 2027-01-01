# Student Library Portal

**A small, full-stack library app for students.** Create an account, find a book, borrow it, and keep track of when it is due. It is also a learning project: the same everyday actions show how a web page, Java server, and database work together.

The interface is branded **Stacks & Shelves**. The project is built with HTML, CSS, and JavaScript in the browser, Java Servlets on the server, and MySQL for saved accounts, books, and loans.

## What you can do

- Sign up and log in with a student roll number.
- Browse and search a sample catalog by title, author, or category.
- Borrow an available book for 14 days and return it from your active-loans list.
- See current availability, loan due dates, and overdue reminders.
- Run the complete app locally with Docker Compose, or package it as a Tomcat web app.

The first account is created through the sign-up page. There is no demo password or pre-created student account.

## How it works

```mermaid
flowchart LR
    Browser["Student's browser<br/>HTML, CSS, JavaScript"] -->|HTTP requests| Servlets["Java Servlets<br/>API and sessions"]
    Servlets --> Service["Library service<br/>validation and loan rules"]
    Service --> DAO["Library DAO<br/>JDBC queries and transactions"]
    DAO --> Database[("MySQL<br/>students, books, loans")]
    Database --> DAO --> Service --> Servlets -->|JSON responses| Browser
```

In everyday terms: the browser shows the catalog and forms; the Java server checks each request and applies the borrowing rules; MySQL remembers the information even after a browser closes. A borrow or return updates both the book count and loan record together, so the two stay in sync.

## Run it with Docker

You need JDK 17+, Maven 3.9+, and [Docker Desktop](https://www.docker.com/products/docker-desktop/) or Docker Engine with the Compose plugin. Build the Java web archive, then start the services from the project folder:

```bash
mvn clean package
docker compose up --build
```

Wait for the `app` service to start, then open <http://localhost:8080/> and create an account. Compose starts MySQL, loads the sample books on the first database startup, and runs the packaged Java web app on Tomcat.

To stop the app, press `Ctrl+C` and run:

```bash
docker compose down
```

The database is kept in a named Docker volume when the containers stop. **For local demonstration only**, Compose includes default database credentials. Before sharing this setup or deploying it anywhere, copy `.env.example` to `.env`, replace every sample value with a strong private value, and keep `.env` out of Git.

## Run it without Docker

Install JDK 17+, Maven 3.9+, Apache Tomcat 10.1, and MySQL 8.4. Create a MySQL database and user, then load the starter tables and catalog:

```bash
mysql -u root -p < database/schema.sql
```

Set these environment variables for the Tomcat process (use the credentials for the MySQL user you created):

```text
LIB_DB_URL=jdbc:mysql://localhost:3306/library_portal?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC
LIB_DB_USER=your_database_user
LIB_DB_PASSWORD=your_database_password
```

Build the deployable application:

```bash
mvn clean package
```

Copy `target/ROOT.war` into Tomcat's `webapps` folder and start Tomcat. Once the app has started, open <http://localhost:8080/>. The database server must be running and reachable by Tomcat.

## Project map

```text
.
├── src/main/java/com/library/   Java API, business rules, JDBC, and security helpers
├── src/main/webapp/              Login, sign-up, dashboard, styles, and browser scripts
├── database/schema.sql           MySQL tables, constraints, indexes, and sample books
├── .github/workflows/build.yml   Build check for pushes and pull requests
├── Dockerfile                    Runs the packaged web app on Tomcat
├── compose.yaml                  Starts the app and MySQL together
└── pom.xml                       Maven build and dependency definitions
```

## Main actions and API

| Action | What happens |
| --- | --- |
| Sign up | Stores the student's name, roll number, email, and a salted password hash. |
| Sign in | Checks the password, then starts a 30-minute server-side session. |
| Browse | Reads active books and the signed-in student's current loans. |
| Borrow | Allows up to five active books per student; records a 14-day due date and reduces available stock in one database transaction. |
| Return | Closes that student's active loan and restores one available copy in a transaction. |
| Sign out | Ends the server-side session. |

The browser uses these endpoints: `POST /api/signup`, `POST /api/login`, `GET /api/session`, `GET /api/books`, `GET /api/loans`, `POST /api/borrow`, `POST /api/return`, and `POST /api/logout`. Requests and responses use regular form fields and JSON. Borrowing, returning, and signing out require a session-specific request token to reduce cross-site request forgery risk.

## Project terms in plain English

- **API — Application Programming Interface:** the set of URLs the browser uses to ask the Java server to do something.
- **CSS — Cascading Style Sheets:** the rules that control the site's colors, spacing, layout, and appearance.
- **HTML — HyperText Markup Language:** the structure and content of each page.
- **HTTP — HyperText Transfer Protocol:** the request-and-response conversation between a browser and a web server.
- **JDBC — Java Database Connectivity:** the standard Java way to connect to a relational database and run SQL.
- **JSON — JavaScript Object Notation:** a simple text format used to send data, such as a list of books, between the browser and server.
- **MVC — Model–View–Controller:** an approach that separates what the user sees (the view), the request handlers (controllers), and data/business operations (model/service). This project uses Servlets as controllers, browser pages as views, and service/DAO classes for rules and data access.
- **SQL — Structured Query Language:** the commands used to create tables and read or change database records.
- **WAR — Web Application Archive:** the packaged Java web app that Tomcat can install and run.
- **CSRF — Cross-Site Request Forgery:** a trick that can try to make a signed-in browser submit an action the user did not intend; this project checks a session-specific token on actions that change data.
- **PBKDF2 — Password-Based Key Derivation Function 2:** a deliberately slow hashing method used here to make stored password hashes harder to guess. The original password is not saved.

## Security and project boundaries

This is a portfolio/demo application, not a finished production library service. It uses parameterized SQL, salted PBKDF2 password hashes, session-based authentication, per-student loan checks, and transactions for stock changes. It does not include librarian/admin screens, password reset, account email verification, production TLS/reverse-proxy configuration, or operational monitoring. Configure secrets and HTTPS before putting a deployment on a public network.

## Build check

The GitHub Actions workflow runs `mvn verify` with Java 17 on pushes to `main` and on pull requests.
