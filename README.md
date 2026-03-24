# 📚 Library Management API

A production-ready RESTful API for managing a library — built with **Spring Boot 3.4.3**, **Java 21**, **Spring Security + JWT**, and **PostgreSQL**.

---

## Table of Contents

- [Tech Stack](#tech-stack)
- [Project Structure](#project-structure)
- [Getting Started](#getting-started)
  - [Prerequisites](#prerequisites)
  - [Run with Docker Compose](#run-with-docker-compose)
  - [Run Locally (without Docker)](#run-locally-without-docker)
- [Configuration](#configuration)
- [Security Setup](#security-setup)
- [API Reference](#api-reference)
  - [Authentication](#authentication)
  - [Books](#books)
  - [Authors](#authors)
  - [Borrowers](#borrowers)
- [Running Tests](#running-tests)
- [Building a Production Image](#building-a-production-image)
- [Bug Fixes Applied](#bug-fixes-applied)

---

## Tech Stack

| Layer | Technology |
|---|---|
| Language | Java 21 |
| Framework | Spring Boot 3.4.3 |
| Security | Spring Security + JWT (jjwt 0.12.3) |
| Persistence | Spring Data JPA + Hibernate |
| Database (prod) | PostgreSQL 16 |
| Database (test) | H2 (in-memory) |
| Build tool | Maven (Maven Wrapper included) |
| Utilities | Lombok 1.18.36 |
| Containerisation | Docker + Docker Compose |

---

## Project Structure

```
src/
├── main/
│   ├── java/com/library/
│   │   ├── LibraryManagementApiApplication.java
│   │   ├── config/
│   │   │   └── SecurityConfig.java          # JWT filter chain, auth provider
│   │   ├── controller/
│   │   │   ├── AuthController.java          # POST /api/auth/login|register
│   │   │   ├── AuthorController.java        # CRUD /api/authors
│   │   │   ├── BookController.java          # CRUD /api/books
│   │   │   └── BorrowerController.java      # Borrow/return /api/borrowers
│   │   ├── dto/
│   │   │   ├── AuthDTO.java                 # Login/Register/Response records
│   │   │   └── BorrowerDTO.java             # BorrowRequest/BorrowResponse records
│   │   ├── exception/
│   │   │   ├── BookNotAvailableException.java
│   │   │   ├── GlobalExceptionHandler.java  # @RestControllerAdvice
│   │   │   └── ResourceNotFoundException.java
│   │   ├── model/
│   │   │   ├── Author.java
│   │   │   ├── Book.java
│   │   │   ├── Borrower.java
│   │   │   └── User.java
│   │   ├── repository/
│   │   │   ├── AuthorRepository.java
│   │   │   ├── BookRepository.java
│   │   │   ├── BorrowerRepository.java
│   │   │   └── UserRepository.java
│   │   ├── security/
│   │   │   ├── JwtFilter.java               # OncePerRequestFilter
│   │   │   ├── JwtUtil.java                 # Token generation & validation
│   │   │   └── UserDetailsServiceImpl.java
│   │   └── service/
│   │       ├── AuthService.java
│   │       ├── AuthorService.java
│   │       ├── BookService.java
│   │       └── BorrowerService.java
│   └── resources/
│       ├── application.yaml                 # PostgreSQL / JWT config
│       └── application-test.yml             # H2 config for tests
└── test/
    └── java/com/library/
        ├── AuthControllerIntegrationTest.java
        ├── AuthorServiceTest.java
        ├── BookControllerIntegrationTest.java
        ├── BookServiceTest.java
        ├── BorrowerServiceTest.java
        └── JwtUtilTest.java
```

---

## Getting Started

### Prerequisites

- **Docker & Docker Compose** — for the fastest path
- OR: **Java 21+** and **PostgreSQL 16+** for local development

### Run with Docker Compose

```bash
# Clone the repository
git clone <repo-url>
cd library-management-api

# Copy the example env file and fill in your values
cp .env.example .env

# Start PostgreSQL + the API (builds image automatically)
docker compose up --build

# API is now available at http://localhost:8080
```

To stop and remove containers:

```bash
docker compose down
```

To also delete the database volume:

```bash
docker compose down -v
```

### Run Locally (without Docker)

1. Start a local PostgreSQL instance and create the database:

```sql
CREATE DATABASE librarydb;
```

2. Copy the example env file and fill in your values:

```bash
cp .env.example .env
```

3. Set environment variables by editing your `.env` file (see [Security Setup](#security-setup) below), then export them:

```bash
export $(cat .env | xargs)
```

4. Build and run:

```bash
./mvnw spring-boot:run
```

---

## Configuration

All configuration is driven by environment variables. **Never hardcode real values in `application.yaml` or commit a populated `.env` file.**

| Environment Variable | Description |
|---|---|
| `DB_HOST` | PostgreSQL host (e.g. `localhost`) |
| `DB_PORT` | PostgreSQL port (e.g. `5432`) |
| `DB_NAME` | Database name (e.g. `librarydb`) |
| `DB_USER` | Database username |
| `DB_PASSWORD` | Database password |
| `JWT_SECRET` | HMAC-SHA256 signing key — **must be at least 32 characters, randomly generated** |

---

## Security Setup

> ⚠️ **Never commit real credentials or secrets to source control.**

### 1. Create your `.env` file

```bash
cp .env.example .env
```

Open `.env` and fill in your actual values. This file is listed in `.gitignore` and will **never** be pushed to GitHub.

### 2. Generate a strong JWT secret

```bash
# Using OpenSSL (recommended)
openssl rand -hex 64

# Or using Node.js
node -e "console.log(require('crypto').randomBytes(64).toString('hex'))"
```

Paste the output as your `JWT_SECRET` value in `.env`.

### 3. Ensure `.gitignore` is in place

Your `.gitignore` must include at minimum:

```
.env
*.env
```

### `.env.example` (safe to commit — no real values)

A template is included in the repository:

```env
DB_HOST=localhost
DB_PORT=5432
DB_NAME=librarydb
DB_USER=your_database_username
DB_PASSWORD=your_database_password
JWT_SECRET=replace_with_a_randomly_generated_64_char_hex_string
```

> 🔐 **Production tip:** Use a secrets manager (AWS Secrets Manager, HashiCorp Vault, GCP Secret Manager) instead of `.env` files in production environments.

---

## API Reference

All endpoints except `/api/auth/**` require a valid JWT bearer token:

```
Authorization: Bearer <your-token>
```

### Authentication

#### Register a new user
```
POST /api/auth/register
Content-Type: application/json

{
  "username": "test1",
  "password": "password123"
}
```
Response `201 Created`:
```json
{
  "token": "eyJhbGc...",
  "username": "test1",
  "role": "ROLE_USER"
}
```

#### Login
```
POST /api/auth/login
Content-Type: application/json

{
  "username": "test1",
  "password": "password123"
}
```
Response `200 OK` — same shape as register.

---

### Books

| Method | Endpoint | Description |
|--------|----------|-------------|
| GET | `/api/books` | List books (paginated, filterable) |
| GET | `/api/books/{id}` | Get a single book |
| POST | `/api/books` | Create a book |
| PUT | `/api/books/{id}` | Update a book |
| DELETE | `/api/books/{id}` | Delete a book |

**Query parameters for `GET /api/books`:**

| Parameter | Type | Default | Description |
|---|---|---|---|
| `page` | int | `0` | Page index (0-based) |
| `size` | int | `10` | Page size |
| `sortBy` | string | `title` | Field to sort by |
| `direction` | string | `asc` | `asc` or `desc` |
| `title` | string | — | Partial, case-insensitive title filter |
| `genre` | string | — | Exact genre filter |
| `available` | boolean | — | Filter by availability |

**Create a book** (optionally link to an author):
```
POST /api/books?authorId=1
Content-Type: application/json

{
  "title": "Clean Code",
  "isbn": "978-0132350884",
  "genre": "Programming",
  "publishedYear": 2008
}
```

---

### Authors

| Method | Endpoint | Description |
|--------|----------|-------------|
| GET | `/api/authors` | List authors (paginated, filterable) |
| GET | `/api/authors/{id}` | Get a single author |
| POST | `/api/authors` | Create an author |
| PUT | `/api/authors/{id}` | Update an author |
| DELETE | `/api/authors/{id}` | Delete an author |

**Query parameters for `GET /api/authors`:** `page`, `size`, `sortBy`, `direction`, `name` (partial match), `nationality`.

---

### Borrowers

| Method | Endpoint | Description |
|--------|----------|-------------|
| POST | `/api/borrowers/borrow` | Borrow a book |
| PUT | `/api/borrowers/{id}/return` | Return a borrowed book |
| GET | `/api/borrowers/active` | List active borrows (paginated) |
| GET | `/api/borrowers/overdue` | List overdue borrows |

**Borrow a book:**
```
POST /api/borrowers/borrow
Content-Type: application/json

{
  "bookId": 1,
  "name": "Test User",
  "email": "test@example.com",
  "dueDays": 14
}
```

Response `200 OK`:
```json
{
  "borrowerId": 42,
  "borrowerName": "Test User",
  "bookTitle": "Clean Code",
  "borrowedAt": "2025-03-21T10:00:00",
  "dueDate": "2025-04-04T10:00:00",
  "status": "ACTIVE"
}
```

---

## Running Tests

Tests use an H2 in-memory database — no external services required.

```bash
# Run all tests
./mvnw test

# Run a specific test class
./mvnw test -Dtest=BookServiceTest

# Run with coverage report (add jacoco plugin to pom.xml)
./mvnw verify
```

The test suite includes:

- **Unit tests** — `BookServiceTest`, `AuthorServiceTest`, `BorrowerServiceTest`, `JwtUtilTest` (Mockito, no Spring context)
- **Integration tests** — `BookControllerIntegrationTest`, `AuthControllerIntegrationTest` (full Spring context, MockMvc, H2)

---

## Building a Production Image

```bash
# Build the Docker image
docker build -t library-api:latest .

# Run the container (inject secrets via environment — never hardcode them)
docker run -p 8080:8080 \
  -e DB_HOST=your-postgres-host \
  -e DB_PASSWORD=your-db-password \
  -e JWT_SECRET=your-strong-secret \
  library-api:latest
```

The image uses a **multi-stage build** and a minimal JRE base (`eclipse-temurin:21-jre-alpine`), resulting in a significantly smaller final image compared to including the full JDK.

---

## Bug Fixes Applied

The following issues were identified and corrected during code review:

| # | File | Type | Issue | Fix |
|---|------|------|-------|-----|
| 1 | `pom.xml` | Compile-time | `<n>` is not a valid Maven POM element — Maven would warn/fail parsing | Changed to `<name>` |
| 2 | `SecurityConfig.java` | Compile-time | Referenced `JwtAuthenticationFilter` which does not exist — the actual class is `JwtFilter` | Changed field type and import to `JwtFilter` |
| 3 | `GlobalExceptionHandler.java` | Runtime | Used a `sealed interface ApiError` as the response body type. Jackson cannot serialize an interface without `@JsonTypeInfo`, causing an `InvalidDefinitionException` at runtime producing empty `{}` responses | Replaced sealed interface hierarchy with two concrete record types: `ErrorResponse` and `ValidationErrorResponse` |
| 4 | `Borrower.java` | Runtime | `email` column declared `unique = true`. This causes a `ConstraintViolationException` when the same person borrows a second book after returning the first, since a new borrower row is inserted with the same email | Removed `unique = true`; uniqueness of active borrows is already enforced by `existsByEmailAndReturnedFalse()` in the service layer |
| 5 | `AuthDTO.java` / `BorrowerDTO.java` | Misleading | Comments referenced "Java 25" and "Spring Boot 4" — the project targets Java 21 / Spring Boot 3.4.3 | Updated comments to reflect the actual versions |