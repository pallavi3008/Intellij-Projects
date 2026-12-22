# Student Management REST API (DTO Pattern)

Spring Boot REST API with Spring Web, Spring Data JPA, Hibernate, MySQL, validation, DTO mapping, exception handling, and soft deletion.

## Requirements
- JDK 17+
- Maven 3.6+
- MySQL 8+ (XAMPP MySQL can be used)
- Postman

## Setup
1. Start MySQL in XAMPP.
2. Create the database:
   ```sql
   CREATE DATABASE student_db;
   ```
3. Edit `src/main/resources/application.properties` and set your MySQL username/password.
4. Open this project in IntelliJ IDEA or VS Code as a Maven project.
5. Run `StudentManagementDtoApplication.java`, or from terminal:
   ```bash
   mvn spring-boot:run
   ```
6. API base URL: `http://localhost:8080`

Hibernate creates/updates the `student` table because `spring.jpa.hibernate.ddl-auto=update`.

## Endpoints
| Method | URL | Purpose |
|---|---|---|
| POST | `/api/students/create` | Create student |
| GET | `/api/students/get?id=1` | Get active student by ID |
| GET | `/api/students/getAll` | List active students |
| PUT | `/api/students/update?id=1` | Update active student |
| DELETE | `/api/students/delete?id=1` | Permanently delete |
| PATCH | `/api/students/delete-soft?id=1` | Soft delete |
| GET | `/api/students/search?name=Rahul` | Search active students by name |

## Create/Update JSON
```json
{
  "name": "Rahul Sharma",
  "email": "rahul.sharma@example.com",
  "age": 21,
  "rollNo": "JECRC2026001",
  "course": "B.Tech AI & DS",
  "semester": 5
}
```

## DTO rule
- `StudentRequestDto` does not contain `id` or `deleted`.
- `StudentResponseDto` contains `id` but does not expose `deleted`.
- Controllers accept/return DTOs, never JPA entities.
- DTO mapping is implemented in `StudentServiceImpl`.

## Expected behavior
- Create returns `201 Created`.
- Successful GET/PUT returns `200 OK`.
- Delete and soft delete return `204 No Content`.
- Missing active student returns `404 Not Found`.
- Invalid request returns `400 Bad Request`.
- Duplicate email/roll number returns `409 Conflict`.
- Soft-deleted students are excluded from get-by-ID, get-all, and search.
