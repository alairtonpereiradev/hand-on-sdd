# users Specification

## Purpose

Manages user creation and retrieval by identifier via a REST API, enforcing input validation, case-insensitive email uniqueness, and secure password hashing without exposing credentials in API responses.

## Requirements

### Requirement: Create user
The system SHALL expose `POST /api/v1/users` accepting JSON with `name`, `email`, and `password`, persist the new user in the database with a generated UUID identifier, a creation timestamp, a normalized email (trimmed and lowercased), and a BCrypt password hash, and return HTTP `201 Created` with a `Location` header pointing to `/api/v1/users/{id}` and a JSON body containing `id`, `name`, `email`, and `createdAt`.

#### Scenario: Successfully create a user
- **WHEN** a client sends `POST /api/v1/users` with a valid `name`, unique `email`, and valid `password`
- **THEN** the system persists the user with a generated UUID and returns HTTP `201 Created`
- **AND** the response includes a `Location` header set to `/api/v1/users/{id}`
- **AND** the response body contains `id`, `name`, `email`, and `createdAt`

#### Scenario: Normalize email and trim name on creation
- **WHEN** a client sends `POST /api/v1/users` with `name` `"  Maria Silva  "` and `email` `"  Maria.Silva@Example.COM  "`
- **THEN** the system trims `name` to `"Maria Silva"` and normalizes `email` to `"maria.silva@example.com"` before persisting
- **AND** the response returns the normalized `name` and `email`

#### Scenario: Password is stored hashed and never exposed
- **WHEN** a user is created via `POST /api/v1/users` with a plaintext `password`
- **THEN** the stored password value in the database is a BCrypt hash distinct from the plaintext password
- **AND** the HTTP response body does not contain `password` or `passwordHash` fields

### Requirement: Validate user creation payload
The system SHALL validate `POST /api/v1/users` request payloads and SHALL reject invalid requests with HTTP `400 Bad Request` in `application/problem+json` format containing field-level error details. Validation SHALL enforce:
- `name`: non-blank and at most 120 characters
- `email`: non-blank, syntactically valid email format, and at most 255 characters
- `password`: non-blank, at least 8 characters, and at most 72 characters

#### Scenario: Reject missing or blank required fields
- **WHEN** a client sends `POST /api/v1/users` with missing or blank `name`, `email`, or `password`
- **THEN** the system returns HTTP `400 Bad Request` with `Content-Type: application/problem+json`
- **AND** the response includes field-level validation error details for each invalid field
- **AND** no user record is persisted

#### Scenario: Reject malformed email
- **WHEN** a client sends `POST /api/v1/users` with an `email` that is not a valid email address (for example, `"invalid-email"`)
- **THEN** the system returns HTTP `400 Bad Request` with a validation error for `email`

#### Scenario: Reject password outside length bounds
- **WHEN** a client sends `POST /api/v1/users` with a `password` shorter than 8 characters or longer than 72 characters
- **THEN** the system returns HTTP `400 Bad Request` with a validation error for `password`

### Requirement: Enforce unique user email
The system SHALL enforce case-insensitive uniqueness of `email` across persisted users at both the service and database constraint levels, and SHALL return HTTP `409 Conflict` in `application/problem+json` format when a creation request uses an email that already exists.

#### Scenario: Reject duplicate email regardless of casing
- **WHEN** a user with email `"ana@example.com"` already exists
- **AND** a client sends `POST /api/v1/users` with email `"ANA@Example.com"`
- **THEN** the system returns HTTP `409 Conflict` with `Content-Type: application/problem+json`
- **AND** no duplicate user record is persisted

### Requirement: Retrieve user by ID
The system SHALL expose `GET /api/v1/users/{id}` to retrieve a persisted user by UUID identifier, returning HTTP `200 OK` with `id`, `name`, `email`, and `createdAt` (never exposing password or password hash), HTTP `404 Not Found` (`application/problem+json`) when no user exists for that UUID, and HTTP `400 Bad Request` (`application/problem+json`) when `{id}` is not a valid UUID.

#### Scenario: Successfully retrieve an existing user
- **WHEN** a user with UUID `{id}` exists in the database
- **AND** a client sends `GET /api/v1/users/{id}`
- **THEN** the system returns HTTP `200 OK` with `id`, `name`, `email`, and `createdAt`
- **AND** the response body does not contain `password` or `passwordHash`

#### Scenario: Return 404 for unknown user ID
- **WHEN** no user exists for a valid UUID `{id}`
- **AND** a client sends `GET /api/v1/users/{id}`
- **THEN** the system returns HTTP `404 Not Found` with `Content-Type: application/problem+json`

#### Scenario: Return 400 for malformed user ID
- **WHEN** a client sends `GET /api/v1/users/not-a-uuid`
- **THEN** the system returns HTTP `400 Bad Request` with `Content-Type: application/problem+json`

### Requirement: List all users
The system SHALL expose `GET /api/v1/users` to retrieve all persisted users ordered by creation timestamp ascending (breaking ties by identifier ascending), returning HTTP `200 OK` with a JSON array of user objects containing `id`, `name`, `email`, and `createdAt`, never exposing password or password hash fields, and returning an empty JSON array when no users exist.

#### Scenario: Retrieve all registered users in creation order
- **WHEN** two or more users exist in the database
- **AND** a client sends `GET /api/v1/users`
- **THEN** the system returns HTTP `200 OK` with a JSON array containing all persisted users ordered by `createdAt` ascending
- **AND** each item contains `id`, `name`, `email`, and `createdAt`
- **AND** no item contains `password` or `passwordHash`

#### Scenario: Return empty list when no users are registered
- **WHEN** no users exist in the database
- **AND** a client sends `GET /api/v1/users`
- **THEN** the system returns HTTP `200 OK` with an empty JSON array `[]`
