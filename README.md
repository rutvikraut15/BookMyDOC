# BookMyDOC – Doctor Appointment Booking REST API

## 1. Project Overview

**BookMyDOC** is a Spring Boot monolithic REST API for managing doctors, patients, and appointment bookings.

It allows users to:
- Browse available doctors and filter them by specialty.
- View details for a specific doctor.
- Book future appointment slots for a patient with a doctor.
- View all appointments for a patient.
- Cancel an existing appointment (soft delete) so the time slot can be booked again.

The core business rule enforced by both the service layer and PostgreSQL is:
> **A doctor must never have two active (`BOOKED`) appointments for the exact same date and time, even when two requests arrive simultaneously.**

---

## 2. Technologies Used

- **Java** 17
- **Spring Boot** 3.4.5
- **Maven** (with Maven Wrapper `mvnw` / `mvnw.cmd`)
- **Spring Web** (REST API)
- **Spring Data JPA** & **Hibernate**
- **PostgreSQL**
- **Flyway** (database migrations and seed data)
- **Jakarta Bean Validation**
- **ModelMapper** (DTO conversion)
- **Lombok** (reducing boilerplate getters/setters/builders)
- **JUnit 5** & **Mockito** (unit testing)
- **Springdoc OpenAPI** (Swagger UI documentation)
- **Docker & Docker Compose** (PostgreSQL setup)

---

## 3. Java and Spring Boot Versions

- Java: `17` (also compiles and runs on Java 21 LTS)
- Spring Boot: `3.4.5`
- Springdoc OpenAPI: `2.8.6`
- ModelMapper: `3.2.1`

---

## 4. Project Structure

```text
BookMyDOC/
├── .env.example
├── .gitignore
├── docker-compose.yml
├── mvnw / mvnw.cmd
├── pom.xml
├── README.md
└── src/
    ├── main/
    │   ├── java/com/bookmydoc/
    │   │   ├── BookMyDocApplication.java
    │   │   ├── config/
    │   │   │   ├── ModelMapperConfig.java
    │   │   │   └── SwaggerConfig.java
    │   │   ├── controller/
    │   │   │   ├── AppointmentController.java
    │   │   │   └── DoctorController.java
    │   │   ├── dto/
    │   │   │   ├── AppointmentRequestDTO.java
    │   │   │   ├── AppointmentResponseDTO.java
    │   │   │   └── DoctorResponseDTO.java
    │   │   ├── entity/
    │   │   │   ├── Appointment.java
    │   │   │   ├── AppointmentStatus.java
    │   │   │   ├── Doctor.java
    │   │   │   └── Patient.java
    │   │   ├── exception/
    │   │   │   ├── AppointmentConflictException.java
    │   │   │   ├── ErrorResponse.java
    │   │   │   ├── GlobalExceptionHandler.java
    │   │   │   └── ResourceNotFoundException.java
    │   │   ├── repository/
    │   │   │   ├── AppointmentRepository.java
    │   │   │   ├── DoctorRepository.java
    │   │   │   └── PatientRepository.java
    │   │   └── service/
    │   │       ├── AppointmentService.java
    │   │       └── DoctorService.java
    │   └── resources/
    │       ├── application.properties
    │       └── db/migration/
    │           └── V1__create_tables_and_seed_data.sql
    └── test/
        └── java/com/bookmydoc/service/
            └── AppointmentServiceTest.java
```

---

## 5. Database Schema Description

The schema is created and seeded automatically on startup by **Flyway** (`V1__create_tables_and_seed_data.sql`). Hibernate runs with `spring.jpa.hibernate.ddl-auto=validate` so it only verifies that the entities match the database tables.

### Tables

1. **`doctors`**
   - `id` (`BIGSERIAL`, PK)
   - `name` (`VARCHAR(100)`, NOT NULL)
   - `specialty` (`VARCHAR(100)`, NOT NULL)
   - `consultation_fee` (`NUMERIC(10,2)`, NOT NULL, `> 0`)
   - `experience_in_years` (`INTEGER`, NOT NULL, `>= 0`)

2. **`patients`**
   - `id` (`BIGSERIAL`, PK)
   - `name` (`VARCHAR(100)`, NOT NULL)
   - `phone` (`VARCHAR(20)`, NOT NULL)
   - `email` (`VARCHAR(150)`, NOT NULL, UNIQUE)

3. **`appointments`**
   - `id` (`BIGSERIAL`, PK)
   - `doctor_id` (`BIGINT`, NOT NULL, FK → `doctors.id`)
   - `patient_id` (`BIGINT`, NOT NULL, FK → `patients.id`)
   - `appointment_time` (`TIMESTAMP`, NOT NULL)
   - `status` (`VARCHAR(20)`, NOT NULL, CHECK `status IN ('BOOKED', 'CANCELLED')`)
   - `created_at` (`TIMESTAMP`, NOT NULL)

### Indexes
- `idx_doctors_specialty` on `LOWER(specialty)` for case-insensitive filtering
- `idx_appointments_patient_id` on `patient_id` for fetching a patient's appointments
- `idx_appointments_doctor_time` on `(doctor_id, appointment_time)`
- `unique_active_doctor_appointment` (**partial unique index**) on `(doctor_id, appointment_time) WHERE status = 'BOOKED'`

### Seed Data
The migration inserts:
- **6 doctors** across Cardiology, Dermatology, Pediatrics, Orthopedics, and Neurology (IDs `1` to `6`).
- **4 patients** (IDs `1` to `4`).

---

## 6. Prerequisites

- Java 17 or later
- Docker & Docker Compose (recommended for PostgreSQL), **or** a local PostgreSQL instance

---

## 7. Environment Variable Configuration

Copy `.env.example` to `.env` if you want to customize database credentials:

| Variable | Default Value | Description |
| --- | --- | --- |
| `SERVER_PORT` | `8080` | Port for the Spring Boot application |
| `DB_NAME` | `bookmydoc` | PostgreSQL database name (used by Docker Compose) |
| `DB_URL` | `jdbc:postgresql://localhost:5432/bookmydoc` | JDBC connection URL |
| `DB_USERNAME` | `postgres` | PostgreSQL username |
| `DB_PASSWORD` | `postgres` | PostgreSQL password |

Never commit real credentials or `.env` files to source control (`.env` is listed in `.gitignore`).

---

## 8. How to Start PostgreSQL

Using Docker Compose:

```bash
docker compose up -d
```

Check that the container is healthy:

```bash
docker compose ps
```

To stop PostgreSQL later:

```bash
docker compose down
```

---

## 9. How to Run the Spring Boot Application

On **Windows (PowerShell)**:

```powershell
.\mvnw.cmd spring-boot:run
```

On **macOS / Linux**:

```bash
./mvnw spring-boot:run
```

On startup, Flyway runs `V1__create_tables_and_seed_data.sql`, Hibernate validates the schema, and the API starts on `http://localhost:8080`.

---

## 10. API Endpoints

| Method | Endpoint | Description | Success Status |
| --- | --- | --- | --- |
| `GET` | `/doctors` | Get all doctors | `200 OK` |
| `GET` | `/doctors?specialty=Cardiology` | Filter doctors by specialty (case-insensitive) | `200 OK` |
| `GET` | `/doctors/{id}` | Get doctor by ID | `200 OK` |
| `POST` | `/appointments` | Book a new appointment | `201 Created` |
| `GET` | `/appointments?patientId=2` | Get all appointments for a patient | `200 OK` |
| `DELETE` | `/appointments/{id}` | Cancel an appointment (soft cancel) | `200 OK` |

---

## 11. Example Requests, Responses & curl Commands

### 1. Get all doctors

```bash
curl -X GET http://localhost:8080/doctors
```

Response (`200 OK`):

```json
[
  {
    "id": 1,
    "name": "Dr. Ananya Sharma",
    "specialty": "Cardiology",
    "consultationFee": 1200.00,
    "experienceInYears": 12
  }
]
```

### 2. Filter doctors by specialty

```bash
curl -X GET "http://localhost:8080/doctors?specialty=Cardiology"
```

### 3. Get doctor by ID

```bash
curl -X GET http://localhost:8080/doctors/1
```

Error response if not found (`404 Not Found`):

```json
{
  "timestamp": "2027-01-05T09:00:00",
  "status": 404,
  "error": "Not Found",
  "message": "Doctor not found with id: 99"
}
```

### 4. Book an appointment

```bash
curl -X POST http://localhost:8080/appointments \
  -H "Content-Type: application/json" \
  -d '{
    "doctorId": 1,
    "patientId": 2,
    "appointmentTime": "2027-01-05T10:30:00"
  }'
```

Response (`201 Created`):

```json
{
  "appointmentId": 1,
  "doctorId": 1,
  "doctorName": "Dr. Ananya Sharma",
  "doctorSpecialty": "Cardiology",
  "patientId": 2,
  "patientName": "Sneha Verma",
  "appointmentTime": "2027-01-05T10:30:00",
  "status": "BOOKED",
  "createdAt": "2026-12-21T12:00:00"
}
```

Error response on double booking (`409 Conflict`):

```json
{
  "timestamp": "2027-01-05T09:00:00",
  "status": 409,
  "error": "Conflict",
  "message": "Doctor already has an appointment at this time"
}
```

### 5. Get appointments by patient

```bash
curl -X GET "http://localhost:8080/appointments?patientId=2"
```

### 6. Cancel an appointment

```bash
curl -X DELETE http://localhost:8080/appointments/1
```

Response (`200 OK`):

```json
{
  "appointmentId": 1,
  "doctorId": 1,
  "doctorName": "Dr. Ananya Sharma",
  "doctorSpecialty": "Cardiology",
  "patientId": 2,
  "patientName": "Sneha Verma",
  "appointmentTime": "2027-01-05T10:30:00",
  "status": "CANCELLED",
  "createdAt": "2026-12-21T12:00:00"
}
```

---

## 12. HTTP Status Codes

- `200 OK` – Successful read or cancellation.
- `201 Created` – Appointment successfully booked.
- `400 Bad Request` – Validation failure (missing fields, past `appointmentTime`, malformed JSON, invalid parameter).
- `404 Not Found` – Doctor, patient, or appointment does not exist.
- `409 Conflict` – Double-booking attempt or cancelling an already-cancelled appointment.
- `500 Internal Server Error` – Unexpected server error (internal stack traces and SQL are never exposed).

---

## 13. Double-Booking Prevention Approach

BookMyDOC uses **two layers** of protection:

1. **Application-level check (user experience):**
   Before inserting a booking, `AppointmentService` checks:
   ```java
   existsByDoctorIdAndAppointmentTimeAndStatus(doctorId, appointmentTime, AppointmentStatus.BOOKED)
   ```
   For normal sequential requests, this immediately throws `AppointmentConflictException` (`409 Conflict`).

2. **Database-level partial unique index (final guarantee):**
   ```sql
   CREATE UNIQUE INDEX unique_active_doctor_appointment
   ON appointments (doctor_id, appointment_time)
   WHERE status = 'BOOKED';
   ```
   In simple terms, this tells PostgreSQL: *"Across all rows whose status is `'BOOKED'`, no two rows are allowed to have the same doctor and appointment time."*

---

## 14. How Concurrent Requests Are Handled

If two requests for Doctor 1 at `2027-01-05T10:30:00` arrive at the exact same millisecond:
1. Both transactions run the `existsBy...` check and both see `false` (no booking yet).
2. Both execute `appointmentRepository.saveAndFlush(appointment)`.
3. PostgreSQL allows the **first** insert to succeed.
4. PostgreSQL immediately rejects the **second** insert because it violates `unique_active_doctor_appointment`.
5. Spring translates that database error into `DataIntegrityViolationException`, rolls back the second transaction cleanly, and `GlobalExceptionHandler` returns `409 Conflict` with `"Doctor already has an appointment at this time"`.

---

## 15. How Cancelled Appointments Release Slots

`DELETE /appointments/{id}` does **not** delete the row from the database. Instead, it updates `status` from `'BOOKED'` to `'CANCELLED'`.

Because the PostgreSQL partial unique index has `WHERE status = 'BOOKED'`, the cancelled row is no longer part of the unique index. Another patient (or the same patient) can immediately book the exact same doctor and time slot again.

Attempting to cancel an appointment that is already `CANCELLED` returns `409 Conflict`.

---

## 16. How to Run Unit Tests

On **Windows (PowerShell)**:

```powershell
.\mvnw.cmd test
```

On **macOS / Linux**:

```bash
./mvnw test
```

Unit tests are in `src/test/java/com/bookmydoc/service/AppointmentServiceTest.java` and use JUnit 5 + Mockito to test:
1. Successful appointment booking (`BOOKED` status saved and returned).
2. Double-booking conflict (`AppointmentConflictException`).
3. Booking in the past (`IllegalArgumentException`).
4. Cancelling an appointment (`CANCELLED` status updated).
5. Rejecting repeated cancellation (`AppointmentConflictException`).

---

## 17. Swagger API Documentation

Once the application is running, open Swagger UI in your browser:

http://localhost:8080/swagger-ui/index.html

---

## 18. Assumptions Made

- Doctors and patients are pre-seeded via Flyway migration for simplicity; CRUD endpoints for creating doctors/patients were not required by the assessment.
- Appointment times are stored and compared as `LocalDateTime` (exact timestamp match, e.g., `2027-01-05T10:30:00`).
- Authentication/authorization (Spring Security/JWT) is intentionally omitted to keep the REST API focused on the assessment requirements.
- Soft cancellation sets `status = 'CANCELLED'` and preserves appointment history.

---

## 19. Future Improvements

- Add pagination and sorting for listing doctors and appointments.
- Add endpoints to create/manage doctors and patients.
- Add a fixed appointment duration check (e.g., 30-minute slots) using PostgreSQL exclusion constraints (`btree_gist`).
- Add Testcontainers-based integration tests to verify real concurrent requests against PostgreSQL in CI.
- Add a `Dockerfile` for containerizing the Spring Boot application alongside PostgreSQL.
