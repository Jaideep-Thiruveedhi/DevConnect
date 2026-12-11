# DevConnect — Lab 01 (Group A)

Group A's DevConnect Lab 01 is based on [ayushsharmasst/DevConnect-2](https://github.com/ayushsharmasst/DevConnect-2). It exposes REST APIs for developers and their projects.

## Setup and run

### Prerequisites

- Java 17 or newer
- PostgreSQL
- The included Maven wrapper (`mvnw.cmd`); a separate Maven installation is not required

Create the default database before starting the application:

```sql
CREATE DATABASE devconnect;
```

### Configuration

The application uses these environment variables and defaults:

| Variable | Default |
| --- | --- |
| `DB_URL` | `jdbc:postgresql://localhost:5432/devconnect` |
| `DB_USERNAME` | `postgres` |
| `DB_PASSWORD` | empty string |

Hibernate schema management is configured with:

```properties
spring.jpa.hibernate.ddl-auto=update
```

The equivalent datasource configuration is:

```properties
spring.datasource.url=${DB_URL:jdbc:postgresql://localhost:5432/devconnect}
spring.datasource.username=${DB_USERNAME:postgres}
spring.datasource.password=${DB_PASSWORD:}
```

To override the defaults in Windows PowerShell:

```powershell
$env:DB_URL = "jdbc:postgresql://localhost:5432/devconnect"
$env:DB_USERNAME = "postgres"
$env:DB_PASSWORD = "your-password"
./mvnw.cmd spring-boot:run
```

The API is available at `http://localhost:8080`.

### Tests

Tests use H2, so PostgreSQL is not required for the test suite. On Windows, run:

```powershell
./mvnw.cmd test
```

## API contract

Base URL: `http://localhost:8080`. All request and response bodies use JSON. IDs and timestamps are server-controlled and must not be supplied in create or update requests. Names, emails, phone numbers, URLs, project titles, and individual skills are limited to 255 characters; biographies and project descriptions are limited to 2,000 characters.

### Endpoints

| Resource | Method | Path | Purpose |
| --- | --- | --- | --- |
| Developer | POST | `/api/v1/developers` | Create a developer |
| Developer | GET | `/api/v1/developers` | List developers |
| Developer | GET | `/api/v1/developers/{id}` | Get a developer |
| Developer | PUT | `/api/v1/developers/{id}` | Completely replace a developer |
| Developer | PATCH | `/api/v1/developers/{id}` | Partially update a developer |
| Developer | GET | `/api/v1/developers/search?skill=Java` | Search developers by skill |
| Project | POST | `/api/v1/projects` | Create a project |
| Project | GET | `/api/v1/projects` | List projects |
| Project | GET | `/api/v1/projects/{id}` | Get a project |
| Project | PUT | `/api/v1/projects/{id}` | Completely replace a project |
| Project | PATCH | `/api/v1/projects/{id}` | Partially update a project |
| Project | GET | `/api/v1/projects/search?skill=Java` | Search projects by skill |
| Project | GET | `/api/v1/projects/developers/{developerId}` | List projects owned by the developer or including the developer as a member |

### Developer fields

Create and full PUT requests accept the following fields. PATCH accepts the same fields, all optional.

| Field | Type | Create / full PUT | Description |
| --- | --- | --- | --- |
| `name` | string | Required | Developer's name |
| `email` | string | Required | Unique email address |
| `phoneNumber` | string | Required | Unique phone number |
| `bio` | string | Required | Developer biography |
| `skills` | array of strings | Optional | Developer skills |
| `linkedInUrl` | string or null | Optional | LinkedIn profile URL |
| `githubUrl` | string or null | Optional | GitHub profile URL |

Developer responses contain:

| Field | Type | Description |
| --- | --- | --- |
| `developerId` | number | Server-generated developer ID |
| `name` | string | Developer's name |
| `email` | string | Email address |
| `phoneNumber` | string | Phone number |
| `bio` | string | Biography |
| `skills` | array of strings | Skills |
| `linkedInUrl` | string or null | LinkedIn profile URL |
| `githubUrl` | string or null | GitHub profile URL |
| `createdAt` | string | Server-generated creation timestamp |
| `updatedAt` | string | Server-generated last-update timestamp |

### Project fields

Create and full PUT requests accept the following fields. PATCH accepts the same fields, all optional.

| Field | Type | Create / full PUT | Description |
| --- | --- | --- | --- |
| `projectTitle` | string | Required | Project title; must be unique for the same owner |
| `description` | string or null | Optional | Project description |
| `skills` | array of strings | Optional | Skills used by or needed for the project |
| `ownerId` | number | Required | ID of the developer who owns the project |
| `githubUrl` | string or null | Optional | Project GitHub URL |
| `memberIds` | array of numbers | Optional | IDs of developers who are project members |

Project responses contain:

| Field | Type | Description |
| --- | --- | --- |
| `projectId` | number | Server-generated project ID |
| `projectTitle` | string | Project title |
| `description` | string or null | Project description |
| `skills` | array of strings | Project skills |
| `ownerId` | number | Owner developer ID |
| `githubUrl` | string or null | Project GitHub URL |
| `memberIds` | array of numbers | Member developer IDs |
| `createdAt` | string | Server-generated creation timestamp |

### Create examples

Create a developer:

```http
POST /api/v1/developers
Content-Type: application/json
```

```json
{
  "name": "Ada Lovelace",
  "email": "ada@example.com",
  "phoneNumber": "+1-555-0100",
  "bio": "Java developer and open-source contributor.",
  "skills": ["Java", "Spring Boot", "PostgreSQL"],
  "linkedInUrl": "https://www.linkedin.com/in/ada-lovelace",
  "githubUrl": "https://github.com/ada-lovelace"
}
```

A successful response is `201 Created`, includes a `Location` header for the new resource, and has a body such as:

```json
{
  "developerId": 1,
  "name": "Ada Lovelace",
  "email": "ada@example.com",
  "phoneNumber": "+1-555-0100",
  "bio": "Java developer and open-source contributor.",
  "skills": ["Java", "Spring Boot", "PostgreSQL"],
  "linkedInUrl": "https://www.linkedin.com/in/ada-lovelace",
  "githubUrl": "https://github.com/ada-lovelace",
  "createdAt": "2026-01-15T10:00:00",
  "updatedAt": "2026-01-15T10:00:00"
}
```

Create a project:

```http
POST /api/v1/projects
Content-Type: application/json
```

```json
{
  "projectTitle": "DevConnect API",
  "description": "A developer collaboration platform.",
  "skills": ["Java", "Spring Boot"],
  "ownerId": 1,
  "githubUrl": "https://github.com/example/devconnect",
  "memberIds": [1, 2]
}
```

A successful response is `201 Created` with a `Location` header and a body such as:

```json
{
  "projectId": 1,
  "projectTitle": "DevConnect API",
  "description": "A developer collaboration platform.",
  "skills": ["Java", "Spring Boot"],
  "ownerId": 1,
  "githubUrl": "https://github.com/example/devconnect",
  "memberIds": [1, 2],
  "createdAt": "2026-01-15T10:05:00"
}
```

### Update and response rules

- **PUT is complete replacement.** Create-required fields remain required. Nullable optional fields can be cleared with explicit `null`, and empty `skills` or `memberIds` arrays clear those collections.
- **PATCH is partial.** Omitted fields and fields explicitly set to `null` remain unchanged. Empty `skills` or `memberIds` arrays clear those collections.
- Successful creates return **201** with a `Location` header. Successful reads and updates return **200**.
- A missing developer or project returns **404**.
- A duplicate developer email or phone number, or a duplicate project title for the same owner, returns **409**.
- Invalid or missing required input returns **400**.
- List and search endpoints return **200** with `[]` when there are no matches.

For example, this PATCH changes `bio`, clears `skills`, and leaves `linkedInUrl` unchanged:

```json
{
  "bio": "Updated biography.",
  "skills": [],
  "linkedInUrl": null
}
```

## Postman collection

Import `DevConnect.postman_collection.json`. It contains all 13 endpoints with sample request bodies and these collection variables:

| Variable | Initial value |
| --- | --- |
| `baseUrl` | `http://localhost:8080` |
| `developerId` | `1` |
| `projectId` | `1` |

After creating resources, update `developerId` and `projectId` to the returned IDs for subsequent requests.

## Verification performed

`./mvnw.cmd test` passes with **2 tests, 0 failures, and 0 errors**. `DevConnectApiIntegrationTests` exercises the HTTP API through MockMvc and verifies the persisted entities after clearing the JPA persistence context.

- [x] All six developer endpoints work: create, list, get by ID, full PUT, partial PATCH, and skill search.
- [x] Developer create and PUT enforce `name`, `email`, `phoneNumber`, and `bio`; responses contain every documented field, including server-controlled `developerId`, `createdAt`, and `updatedAt`.
- [x] All seven project endpoints work: create, list, get by ID, full PUT, partial PATCH, skill search, and lookup by owner-or-member developer ID.
- [x] Project create and PUT enforce `projectTitle` and `ownerId`; responses contain every documented field, including server-controlled `projectId` and `createdAt`.
- [x] PUT performs complete replacement and permits nullable optional fields to be cleared; PATCH leaves omitted and explicit-null fields unchanged.
- [x] Empty `skills` and `memberIds` arrays clear their collections for both PUT and PATCH.
- [x] Creates return 201 with `Location`; reads and updates return 200; missing resources return 404; invalid required input returns 400.
- [x] Duplicate developer email/phone and duplicate project title for the same owner return 409.
- [x] List and skill-search endpoints return 200 and an empty array when no records match; project developer lookup includes both owned and member projects.
- [x] The H2-backed test suite passes with `./mvnw.cmd test` on Windows.

The only environment-specific check not performed is startup against a local PostgreSQL server and a PostgreSQL-backed application restart. To complete that manual check, configure the database above, start the application, create records through Postman, restart it, and confirm those records remain. No implementation work is incomplete.
