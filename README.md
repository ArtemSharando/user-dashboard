# User Dashboard

Small Kotlin/Vaadin web application with PostgreSQL persistence, simple session authentication,
role-based UI behavior, and automatic seed data.

## Run

```bash
docker-compose up
```

The application is available at http://localhost:8080.

Default credentials:

| Role | Email | Password |
| --- | --- | --- |
| Admin | `admin@example.com` | `admin` |
| User | `user@example.com` | `user` |

On startup Flyway applies database migrations and the application seeds two login accounts plus
500 test users when they are missing.

## REST API

REST endpoints are protected with HTTP Basic authentication using the same accounts as the UI.

```bash
curl -u admin@example.com:admin "http://localhost:8080/api/users?page=0&size=25&sort=name&direction=asc"
```

Available endpoints:

| Method | Path | Role |
| --- | --- | --- |
| `GET` | `/api/users` | User/Admin |
| `POST` | `/api/users` | Admin |
| `PUT` | `/api/users/{id}` | Admin |
| `DELETE` | `/api/users/{id}` | Admin |

User create/update/delete operations are written to `user_audit_logs`.

## Stack

- Kotlin
- Gradle Kotlin DSL
- Spring Boot
- Vaadin 25
- KaribuDSL
- PostgreSQL
- Docker Compose
