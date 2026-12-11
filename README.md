# DevConnect — GROUP B

**Starter repository:** https://github.com/ayushsharmasst/DevConnectGroupB

## Overview

DevConnect is a REST API for managing developers, their skills, and collaborative projects. Developers can own or join projects, project membership has a role and join timestamp, and skills are shared across developers and projects.

## Tech stack

- Java 17
- Spring Boot 4.1.2
- Spring MVC
- Spring Data JPA and Hibernate
- PostgreSQL (runtime) and H2 (tests)
- Maven Wrapper

## Architecture

Spring MVC exposes REST endpoints; service logic enforces validation, membership, and replacement/patch rules; Spring Data JPA repositories persist entities through Hibernate. API requests and responses use DTOs rather than returning entities.

- **Developer**: profile data and a collection of skills; owns projects and participates through memberships.
- **Project**: title, description, status, owner, skills, and memberships.
- **Skill**: reusable name/category data, matched case-insensitively by name.
- **ProjectMember**: join entity linking a developer and project, with `memberRole` and server-managed `joinedAt`.
- **MemberRole**: `OWNER`, `ADMIN`, `MENTOR`, or `CONTRIBUTOR`.
- **ProjectStatus**: `OPEN`, `IN_PROGRESS`, `COMPLETED`, or `CANCELLED`.

## Setup and configuration

Prerequisites: JDK 17 and PostgreSQL. The Maven Wrapper supplies Maven.

| Setting | Default |
| --- | --- |
| `DB_URL` | `jdbc:postgresql://localhost:5432/devconnectB` |
| `DB_USERNAME` | `devconnect_b` |
| `DB_PASSWORD` | Empty (`${DB_PASSWORD:}`) |
| JPA DDL | `spring.jpa.hibernate.ddl-auto=update` |

The empty password default is intentional. Supply local credentials through environment variables; never commit a real password.

Run the following in `psql` as a PostgreSQL administrator, replacing the placeholder with a local-only password:

```sql
CREATE ROLE devconnect_b WITH LOGIN PASSWORD 'replace-with-your-local-password';
CREATE DATABASE "devconnectB" OWNER devconnect_b;
```

The double quotes in `CREATE DATABASE "devconnectB"` preserve the uppercase **B**. Without quotes, PostgreSQL folds the identifier to lowercase, producing a different database name. The application initializes its JVM timezone as UTC before opening the datasource, avoiding operating-system timezone alias incompatibilities.

For the current Windows PowerShell session, configure environment variables as needed:

```powershell
$env:DB_URL="jdbc:postgresql://localhost:5432/devconnectB"
$env:DB_USERNAME="devconnect_b"
$env:DB_PASSWORD="replace-with-your-local-password"
```

Run the application from the repository root:

```powershell
./mvnw.cmd spring-boot:run
```

The API base URL is `http://localhost:8080`.

## API

All endpoints use JSON request/response bodies. List and search endpoints return arrays, including `200 OK` with `[]` when there are no matches.

### Developers

| Method | Endpoint | Purpose |
| --- | --- | --- |
| POST | `/api/v1/developers` | Create a developer |
| GET | `/api/v1/developers` | List developers |
| GET | `/api/v1/developers/{id}` | Get a developer |
| PUT | `/api/v1/developers/{id}` | Fully replace a developer |
| PATCH | `/api/v1/developers/{id}` | Partially update a developer |
| GET | `/api/v1/developers/search?skill=Java` | Search developers by skill |

**Create/PUT fields**

| Field | Description |
| --- | --- |
| `name`, `email`, `phoneNumber`, `bio` | Required profile strings |
| `yearsOfExperience` | Required integer |
| `city` | Optional city |
| `gitHubUrl`, `linkedInUrl` | Optional profile URLs |
| `skills` | Optional array of `{ "name", "category" }` objects |

**Response fields:** `developerId`, all request fields above, `skills` as `{ "skillId", "name", "category" }`, `createdAt`, and `updatedAt`.

Create example:

```json
{
  "name": "Asha Rao",
  "email": "asha.rao@example.com",
  "phoneNumber": "+91-9000000001",
  "bio": "Backend developer building Spring services.",
  "city": "Bengaluru",
  "yearsOfExperience": 5,
  "gitHubUrl": "https://github.com/asha-rao-example",
  "linkedInUrl": "https://www.linkedin.com/in/asha-rao-example",
  "skills": [
    { "name": "Java", "category": "Language" },
    { "name": "Spring Boot", "category": "Framework" }
  ]
}
```

Response example:

```json
{
  "developerId": 1,
  "name": "Asha Rao",
  "email": "asha.rao@example.com",
  "phoneNumber": "+91-9000000001",
  "bio": "Backend developer building Spring services.",
  "city": "Bengaluru",
  "yearsOfExperience": 5,
  "gitHubUrl": "https://github.com/asha-rao-example",
  "linkedInUrl": "https://www.linkedin.com/in/asha-rao-example",
  "skills": [
    { "skillId": 1, "name": "Java", "category": "Language" }
  ],
  "createdAt": "server-generated timestamp",
  "updatedAt": "server-generated timestamp"
}
```

### Projects

| Method | Endpoint | Purpose |
| --- | --- | --- |
| POST | `/api/v1/projects` | Create a project |
| GET | `/api/v1/projects` | List projects |
| GET | `/api/v1/projects/{id}` | Get a project |
| PUT | `/api/v1/projects/{id}` | Fully replace a project |
| PATCH | `/api/v1/projects/{id}` | Partially update a project |
| GET | `/api/v1/projects/search?skill=Java` | Search projects by skill |
| GET | `/api/v1/projects/developers/{developerId}` | List projects the developer owns or belongs to |

**Create/PUT fields**

| Field | Description |
| --- | --- |
| `title`, `description` | Required project strings |
| `status` | `OPEN`, `IN_PROGRESS`, `COMPLETED`, or `CANCELLED`; `null` defaults to `OPEN` on create/PUT |
| `ownerId` | Required owning developer ID |
| `skills` | Optional array of `{ "name", "category" }` objects |
| `members` | Optional array of `{ "developerId", "memberRole" }` objects |

**Response fields:** `projectId`, `title`, `description`, `status`, `ownerId`, skill summaries, `members` as `{ "developerId", "memberRole", "joinedAt" }`, `createdAt`, and `updatedAt`.

Create example:

```json
{
  "title": "Group B Collaboration Platform",
  "description": "A project for matching developers by skills.",
  "status": "OPEN",
  "ownerId": 1,
  "skills": [
    { "name": "Java", "category": "Language" }
  ],
  "members": [
    { "developerId": 2, "memberRole": "CONTRIBUTOR" }
  ]
}
```

The owner automatically receives an `OWNER` membership. Non-owner members may be `ADMIN`, `MENTOR`, or `CONTRIBUTOR`; assigning `OWNER` to a non-owner returns `400`. Retained members keep their original `joinedAt`. An empty `members` array means owner-only membership.

### Update, lookup, and response rules

- **PATCH:** omitted fields and explicitly `null` fields remain unchanged. An empty `skills` array clears skills; an empty project `members` array makes the project owner-only.
- **PUT:** full replacement. Optional `null` fields are cleared, `null` skills become empty, `null` members become owner-only, and `null` project status becomes `OPEN`.
- **Skills:** reused case-insensitively by name. When an existing skill is reused, its existing category is retained.
- **IDs and timestamps:** `developerId`, `projectId`, `skillId`, `createdAt`, `updatedAt`, and `joinedAt` are server-controlled. Entities are never returned directly.

| Condition | Response |
| --- | --- |
| Successful create | `201 Created` with a `Location` header |
| Successful read or update | `200 OK` |
| Empty list or search result | `200 OK` with `[]` |
| Invalid request, including a non-owner `OWNER` membership | `400 Bad Request` |
| Unknown resource or relationship ID | `404 Not Found` |
| Duplicate developer email, phone number, or profile URL | `409 Conflict` |
| Duplicate project title for the same owner | `409 Conflict` |

## Testing

Run the H2-backed test suite on Windows:

```powershell
./mvnw.cmd test
```

To exercise the API manually:

1. Start PostgreSQL and the application.
2. Import `DevConnect.postman_collection.json` into Postman.
3. The collection provides `baseUrl=http://localhost:8080`, `developerId=1`, `secondDeveloperId=2`, and `projectId=1`; adjust IDs to match created resources.
4. Create developers before projects, then use the request samples for reads, searches, PUT, and PATCH.

## Verification results

- `./mvnw.cmd clean package` — **BUILD SUCCESS**, with **3 tests run, 0 failures, and 0 errors**.
- `DevConnectApiIntegrationTests` — all 13 endpoint categories through MockMvc, including DTO contracts, create/list/get, PUT/PATCH, matching and empty skill searches, unknown IDs, invalid relationships, duplicate conflicts, null handling, membership timestamps, and persisted-state reloads.
- `PersistenceRestartTests` — writes to a file-backed database, closes the complete Spring application, starts a fresh context, and verifies developer, project, skill, and membership persistence.
- `DevConnectApplicationTests` — application context startup.
- Packaged JAR verified against **PostgreSQL 17.12** in Docker: all 13 endpoints were exercised through real HTTP requests, followed by an application stop/restart and successful retrieval of the same records and relationships.
- `DevConnect.postman_collection.json` — valid Postman v2.1 collection containing 13 requests.

See `SUBMISSION_CHECKLIST.md` for the requirement-by-requirement audit. Authentication, pagination, and global exception handling are outside this lab's scope. PostgreSQL timestamp values have microsecond precision, so JSON timestamps can be normalized from nanoseconds after a database reload without changing the stored record.
