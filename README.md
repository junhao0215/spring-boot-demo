# Demo Spring Boot REST API

A Spring Boot REST API with PostgreSQL, Liquibase-managed schema, JWT authentication, and task management.

The application and PostgreSQL use `Asia/Shanghai` (GMT+08:00). API timestamp fields are returned with a `+08:00` offset; PostgreSQL stores timestamp instants and Hibernate binds them in UTC.

## Prerequisites

- Docker Desktop (or Docker Engine) with Docker Compose
- JDK 21 only if you want to run the application directly on your computer instead of in Docker
- PowerShell on Windows, or a terminal with equivalent commands on other platforms

## Start with Docker

1. Copy the local environment template and edit it:

   ```powershell
   Copy-Item .env.example .env
   notepad .env
   ```

   Set `POSTGRES_PASSWORD` to a local database password and `JWT_SECRET` to a random secret of at least 32 characters. You can generate a secret in PowerShell with:

   ```powershell
   $bytes = New-Object byte[] 32
   $rng = [System.Security.Cryptography.RandomNumberGenerator]::Create()
   $rng.GetBytes($bytes)
   [Convert]::ToBase64String($bytes)
   $rng.Dispose()
   ```

2. Build the application image and start the database and application containers:

   ```powershell
   docker compose up --build -d
   docker compose ps
   ```

   Compose waits for PostgreSQL to become healthy before starting the application.    The API is available at `http://localhost:8080`. Docker Compose creates the PostgreSQL database, and on first startup Liquibase automatically creates the application tables in it. Hibernate validates the schema; future schema changes should be added as new formatted SQL changesets under `src/main/resources/db/changelog/changes` and imported by the master changelog.

   To follow application logs:

   ```powershell
   docker compose logs -f app
   ```

   Press `Ctrl+C` to stop following logs; the containers keep running.

### Optional: run Spring Boot directly on your computer

If you prefer to run the app outside Docker, start only PostgreSQL and use the Maven wrapper:

```powershell
docker compose up -d postgres
.\mvnw.cmd spring-boot:run
```

The `.env` values configure the local app and the database container.

## Initial local login accounts

There is no public registration endpoint. On first startup, Liquibase creates two local demo accounts and stores BCrypt password hashes in PostgreSQL:

| User ID | Password |
| --- | --- |
| `user1` | `password123` |
| `user2` | `password456` |

These are fixed, intentionally weak credentials for local demo only.

The login API checks each submitted password against the stored BCrypt hash; the plaintext password is not stored in the database.

### Use the Postman collection

Import the self-contained collection from the [`postman`](./postman) folder:

- [`Demo API.postman_collection.json`](./postman/Demo%20API.postman_collection.json)

The collection uses `baseUrl=http://localhost:8080`. Enter the user ID and password directly in the **Authentication → Login** request body; credentials are not stored in collection variables. Send Login first; the response script saves both tokens and the access-token expiry. Before other requests, the collection automatically refreshes the access token when it is within 30 seconds of expiry. This works until the refresh session expires 15 minutes after login; after that, run Login again. The **Authentication → Refresh access token** request is also available for manual refresh. **Authentication → Logout** revokes the session and clears the saved tokens after a successful response. The collection's built-in demo accounts are for local use only; do not use or share them in production.

Task IDs are not saved in collection variables. Copy the `id` from a task response and enter it in the `taskId` query parameter, path parameter, or request body for each task request that needs one.

## Task API

All task endpoints require a valid bearer token.

| Method | Endpoint | Purpose |
| --- | --- | --- |
| `POST` | `/api/tasks/create` | Create a task. Example body: `{"title":"Prepare release","description":"Release checklist"}`. New tasks always start in `TODO`. |
| `GET` | `/api/tasks/list` | List tasks created by or assigned to the caller with only `id`, `title`, `description`, and `status`. |
| `GET` | `/api/tasks/assignable-users` | List registered user IDs that can be assigned to tasks, sorted by user ID. |
| `GET` | `/api/tasks/status-options` | List valid status values: `TODO`, `IN_PROGRESS`, and `COMPLETED`. |
| `GET` | `/api/tasks/view?taskId=<uuid>` | View all details of a task visible to the caller. |
| `PUT` | `/api/tasks/update` | Update title and description with `{"taskId":"<uuid>","title":"Prepare release","description":"Release checklist"}` (creator only). |
| `PUT` | `/api/tasks/assign` | Assign an existing user with `{"taskId":"<uuid>","assigneeUserId":"user-123"}`. Reassignment returns `409 Conflict`. |
| `PATCH` | `/api/tasks/update-status` | Update status with `{"taskId":"<uuid>","status":"IN_PROGRESS"}`. Only the assignee may change status; an unassigned task must first be assigned. |
| `DELETE` | `/api/tasks/{taskId}` | Soft-delete a task created by the caller. |

Statuses are `TODO`, `IN_PROGRESS`, and `COMPLETED`. New tasks always start in `TODO`. An unassigned task is visible only to its creator; after assignment, it is visible to the creator and assignee. The creator can update the title and description, delete their tasks, and assign an unassigned task once. A second assignment attempt returns `409 Conflict`; tasks cannot be reassigned. Only the assignee can change status after assignment; an unassigned task has no status updater. The assignee cannot edit the title or description or delete the task. Deletion sets the `deleted` Boolean column to `TRUE`; the row remains in the database but is hidden from task APIs for every user.

## Stop the application

Stop Spring Boot with `Ctrl+C`, then stop PostgreSQL:

```powershell
docker compose down
```

The PostgreSQL data volume is preserved, so data remains available the next time you run `docker compose up -d`. To permanently remove the local database and all its data, use `docker compose down -v`.

All API errors return JSON with `errorCode` (the HTTP status number) and `errorMsg`. Validation messages are included in `errorMsg`; unexpected server errors are logged and return a generic message without exposing internal details.
