# Spec Delta

## ADDED Requirements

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
