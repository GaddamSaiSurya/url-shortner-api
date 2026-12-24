# URL Shortener API

A scalable URL shortening backend built with **Java 21, Spring Boot 3, PostgreSQL, Redis and Docker**.

## Features

- REST API for creating and retrieving shortened URLs.
- Secure random Base62 short-code generation.
- URL expiration support.
- PostgreSQL persistence with Flyway database migrations.
- Redis cache-aside strategy for faster redirects.
- Redis-based token bucket rate limiting using Lua scripts.
- Atomic click-count updates.
- Asynchronous click-event tracking.
- Daily and total click analytics.
- Docker Compose deployment with persistent volumes.
- Spring Boot Actuator health and information endpoints.
- Unit and integration tests.

## Tech Stack

| Technology | Purpose |
|---|---|
| Java 21 | Backend language |
| Spring Boot 3 | REST API |
| Spring Data JPA / Hibernate | Database access |
| PostgreSQL | Persistent storage |
| Redis | Caching and rate limiting |
| Flyway | Database migrations |
| Maven | Build management |
| Docker Compose | Container orchestration |
| JUnit / Mockito | Testing |

## Architecture

```text
             Client
               |
               v
        Spring Boot API
               |
       +-------+-------+
       |               |
       v               v
   PostgreSQL        Redis
   (Persistence)     (Cache)
       |               |
       v               v
 Click Analytics   Rate Limiting
```

## Run Locally with Docker

### Prerequisites

- Docker Desktop
- Git

### 1. Clone the repository

```bash
git clone https://github.com/GaddamSaiSurya/url-shortner-api.git
cd url-shortner-api
```

### 2. Configure environment variables

Create a `.env` file in the project root:

```env
DB_PASSWORD=your_strong_password
```

### 3. Start the application

```bash
docker compose up -d --build
```

The services will start:

| Service | Address |
|---|---|
| API | http://localhost:8080 |
| PostgreSQL | localhost:5432 |
| Redis | localhost:6379 |

### 4. Check application health

```bash
curl http://localhost:8080/actuator/health
```

## API Endpoints

### Create a short URL

`POST /urls`

Request:

```json
{
  "originalUrl": "https://example.com"
}
```

Response: `201 Created`

### Retrieve all URLs

`GET /urls`

### Retrieve URL by ID

`GET /urls/{id}`

### Retrieve URL by short code

`GET /urls/code/{shortCode}`

### Redirect

`GET /{shortCode}`

Returns an HTTP `302` redirect to the original URL.

### Total click analytics

`GET /urls/{id}/analytics/total`

### Daily click analytics

`GET /urls/{id}/analytics/daily?from=2026-12-01&to=2026-12-31`

## Monitoring

- Health: `/actuator/health`
- Application information: `/actuator/info`

## Run Tests

```bash
./mvnw clean verify
```

On Windows:

```powershell
.\mvnw clean verify
```

## Stop the Application

```bash
docker compose down
```

Docker volumes are retained, so database data persists.

## Author

**Sai Surya**

GitHub: [GaddamSaiSurya](https://github.com/GaddamSaiSurya)