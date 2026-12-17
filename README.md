# Selassie's Table: Reservations API

Starter repository for the **Spring Web Fundamentals** applied lab. Read the lab
brief alongside this repository; it explains the business, what you must deliver,
and how your work is assessed.

## What this is

The working, layered Spring Boot API (Spring Boot 4.1, JDK 21) that Selassie's Table's
booking app uses today: controller, service and repository layers, request and response
DTOs with validation, and a global error handler. It stores data in memory.

## Running it

Needs JDK 21 and Maven 3.9+. No database: everything is kept in memory and reset on restart.

```bash
mvn spring-boot:run      # starts the API on http://localhost:8080
mvn test                 # runs the existing tests
```

The API description is at `http://localhost:8080/swagger-ui.html`.

## The endpoints today

| Method | Path | What it does |
| --- | --- | --- |
| GET | `/api/tables` | List the tables |
| GET | `/api/tables/{id}` | Fetch one table |
| POST | `/api/tables` | Add a table |
| PUT | `/api/tables/{id}` | Change a table |
| DELETE | `/api/tables/{id}` | Remove a table |
| GET | `/api/reservations` | List reservations (optional `?date=YYYY-MM-DD`) |
| GET | `/api/reservations/{id}` | Fetch one reservation |
| POST | `/api/reservations` | Make a reservation |
| PUT | `/api/reservations/{id}` | Change a reservation |
| DELETE | `/api/reservations/{id}` | Cancel a reservation |

The booking app depends on these endpoints, and the existing tests describe how they
behave today. They are unchanged.

## Retry-safe bookings (new)

| Method | Path | What it does |
| --- | --- | --- |
| POST | `/api/bookings` | Reserve a table. Requires an `Idempotency-Key` header; a retry with the same key returns the original booking |
| GET | `/api/bookings/{id}` | Fetch one booking with its history |
| GET | `/api/bookings` | List bookings (optional `?date=YYYY-MM-DD&tableId=`) |
| POST | `/api/bookings/{id}/cancellation` | Cancel a booking (kept, with status `CANCELLED`) |
| GET | `/api/tables/{id}/availability?date=YYYY-MM-DD` | Free sittings at a table on a day |

Example:

```bash
curl -i -X POST http://localhost:8080/api/bookings \
  -H 'Content-Type: application/json' \
  -H 'Idempotency-Key: 7d0f3c2e-1b7a-4c1e-9a55-2f1a9e0c4b11' \
  -d '{"tableId":3,"date":"2099-12-24","time":"19:30","partySize":3,
       "guestName":"Yaa Boateng","phone":"0209988776"}'
```

Send the same command again and you get the same booking back, with
`Idempotent-Replayed: true`.

## Errors

Every 4xx response has the same shape:

```json
{"timestamp":"...","status":409,"error":"Conflict",
 "message":"Table 3 is already booked 19:30-21:30 on 2099-12-24","fields":{}}
```

For 400 responses, `fields` names each bad field. Status codes: 400 invalid input, 404 unknown
table or booking, 409 table already booked, 422 idempotency key reused with a different body.

## Configuration

`src/main/resources/application.properties`: `booking.sitting-length` (default 2 hours),
`booking.first-sitting` / `booking.last-sitting` (12:00 to 21:00), `booking.slot-interval`.

## Documents

- [DESIGN.md](DESIGN.md): API design, retry behaviour and design rationale
- [TESTING.md](TESTING.md): what the tests cover and what they don't
