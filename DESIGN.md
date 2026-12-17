# DESIGN.md: Reserve a table (retry-safe bookings)

Selassie's Table, Spring Web Fundamentals lab. Sections 1-11 were committed **before** any code change. Section 12 (the rationale) was added as the work went on.

## 1. The problem in one paragraph

When the booking app's request times out, it retries, and today `POST /api/reservations` creates a second reservation every time. Nothing stops two diners getting the same table at the same time, and nothing tells the caller clearly that a table is taken. The existing endpoints must keep behaving exactly as they do now, because the app depends on them.

## 2. Decision: a new resource, existing endpoints untouched

The new feature is a new resource, **`/api/bookings`**. The ten endpoints under `/api/tables` and `/api/reservations` are not changed in any way.

- Adding a duplicate or conflict check to `POST /api/reservations` would change how an existing endpoint behaves: a request that returns 201 today would start returning 409. That is a breaking change for the app.
- A new resource lets the app move over to the safe path when it's ready, while the old path keeps working.
- The legacy endpoints keep their known gaps (see §9). New clients should use `/api/bookings`.

## 3. Resource model

**Booking**

| Field | Type | Notes |
|---|---|---|
| `id` | Long | server-assigned |
| `tableId` | Long | must reference an existing table |
| `date` | LocalDate | today or later |
| `time` | LocalTime | start of the sitting |
| `partySize` | int | 1 to the table's seats |
| `guestName` | String | 1-100 chars |
| `phone` | String | 7-20 digits, optional leading `+`; stored but **not returned** in responses (personal data) |
| `status` | enum | `CONFIRMED`, `CANCELLED` (the waitlist adds more, see §8) |
| `createdAt` | Instant | server time |
| `history` | list of events | `CREATED`, `CANCELLED`, ... with timestamps. Append-only, never edited. |

**Slot rule.** A sitting lasts **2 hours** (`booking.sitting-length=PT2H`, configurable). Sittings may start between 12:00 and 21:00 (`booking.first-sitting`, `booking.last-sitting`). Two bookings clash when they are for the same table on the same date and their sittings overlap. Only `CONFIRMED` bookings and legacy reservations hold a slot. Legacy reservations count too, so a new booking can never land on top of an old one.

**Idempotency record** (internal, never exposed): `key -> (original request details, bookingId)`. A retry is recognised by comparing the new request's details with the stored ones for equality.

## 4. Endpoints

| Verb | URI | Purpose | Success | Errors |
|---|---|---|---|---|
| POST | `/api/bookings` | Reserve a table. Requires the `Idempotency-Key` header. | **201** + `Location: /api/bookings/{id}` | 400, 404, 409, 422 |
| GET | `/api/bookings/{id}` | Fetch one booking, including its history | **200** | 404 |
| GET | `/api/bookings?date=&tableId=` | List bookings, optionally filtered | **200** | 400 (bad filter format) |
| GET | `/api/tables/{id}/availability?date=` | Free sittings at a table (the improvement, §10) | **200** | 400, 404 |
| POST | `/api/bookings/{id}/cancellation` | Cancel a booking. Status becomes `CANCELLED` and nothing is deleted. | **200** with the booking | 404 |

**Request** (`BookingRequest`, Bean Validation):
```json
{ "tableId": 3, "date": "2026-12-24", "time": "19:30", "partySize": 3,
  "guestName": "Yaa Boateng", "phone": "0209988776" }
```
Header: `Idempotency-Key: 5f1c...` (client-generated, e.g. a UUID; required; 1-64 chars)

**Response** (`BookingResponse`, the entity never leaves the service):
```json
{ "id": 7, "tableId": 3, "date": "2026-12-24", "time": "19:30", "partySize": 3,
  "guestName": "Yaa Boateng", "status": "CONFIRMED", "createdAt": "2026-12-17T18:50:00Z",
  "history": [ { "type": "CREATED", "at": "2026-12-17T18:50:00Z" } ] }
```

**Errors** use the existing `ApiError` shape from `GlobalExceptionHandler`: `{timestamp, status, error, message, fields}`. I extend that handler and don't add a second one.

## 5. Status codes and why

| Code | When | Why this code |
|---|---|---|
| **201 Created** | First successful POST, **and** the replay of it | A new resource exists at `Location`. The replay returns the exact same 201, so a client that lost the first response sees what it would have seen. |
| **200 OK** | GET, cancellation (first time and repeats) | Nothing new is created. Cancelling an already-cancelled booking returns the same state, which makes it idempotent. |
| **400 Bad Request** | Bean Validation fails, malformed JSON, missing/blank/over-long `Idempotency-Key`, `partySize` larger than the table's seats, time outside opening hours | The client sent something wrong. `fields` says which field, e.g. `{"partySize": "exceeds the 2 seats at table 1"}`. |
| **404 Not Found** | Unknown `tableId` in the body, unknown booking id | Matches how the existing API already treats an unknown table on `POST /api/reservations`, so the API stays consistent. |
| **409 Conflict** | The table is already held for an overlapping sitting | The request is valid but clashes with the current state of the server. Sending it again won't help unless that state changes. |
| **422 Unprocessable Content** | Same `Idempotency-Key` reused with a **different** body | A client bug, not a slot clash. This follows the IETF Idempotency-Key draft, and keeps 409 meaning one thing only: "slot taken". |

## 6. Same request twice: exact behaviour

Example: client sends `POST /api/bookings`, key `K1`, body `B`, for table 3, 2026-12-24 19:30.

| # | Request | Server does | Response | State after |
|---|---|---|---|---|
| 1 | K1 + B (first time) | Validates the body and key, takes the write lock, finds no K1, checks table exists, seats, opening hours, slot free, saves booking #7, records `K1 -> (B, 7)` | **201**, `Location: /api/bookings/7` | 1 booking (#7, CONFIRMED). 1 key record. |
| 2 | K1 + B (retry, response lost) | Takes the write lock, finds K1 with the same details, and **does not** run the create logic | **201**, same body, same `Location`, plus header `Idempotent-Replayed: true` | **Unchanged**: still exactly 1 booking. |
| 3 | K1 + B' (different body) | Finds K1 with different details | **422** | Unchanged |
| 4 | K2 + B (new key, same table and slot) | Treated as a new attempt. The slot is held by #7. | **409** "Table 3 is already booked 19:30-21:30 on 2026-12-24" | Unchanged |
| 5 | K1 + B arriving **twice at once** | Key lookup, checks and save all run inside one service-wide write lock, so the second request only starts once the first has saved K1. It then replays. | Both get **201** with id 7 | 1 booking |

The key lookup happens **before** the slot check. That's why the retry in row 2 gets 201 and not a 409 against its own booking.

## 7. Where the logic lives (layers)

- **`BookingController`** handles HTTP only: reads the header and body, triggers `@Valid`, calls the service, builds the 201 + `Location`. No business rules.
- **`BookingService`** holds all the rules: idempotency lookup, seat check, locking, status changes, the history log. Dependencies come in through the constructor.
- **`AvailabilityService`** owns the sitting rules (opening hours, and which sittings hold a table). Both `BookingService` and the availability endpoint use it, so the rule exists once.
- **`BookingMapper`** converts DTOs to and from the domain, so the `Booking` entity never reaches a controller.
- **`BookingRepository`** + **`IdempotencyKeyStore`** do in-memory storage only, the same style as the existing repositories.
- **`GlobalExceptionHandler`** (existing) is extended with `ConflictException` -> 409, `IdempotencyKeyReuseException` -> 422, `InvalidFieldException` -> 400 with `fields`, and a missing header -> 400. Malformed JSON, a bad path id or a missing query parameter on the **new** endpoints -> 400 via `BookingRequestErrorHandler` (see §9). All of them use the same `ApiError` shape.

## 8. The coming change: waitlist, without a rewrite

- **`status` is already an enum.** The waitlist adds `WAITLISTED`, `OFFERED` and `EXPIRED`. There are no new fields on existing values and no change to what `CONFIRMED` means.
- **`history` is append-only events**, so "joined waitlist" and "offered table" are just new event types.
- **The 409 body is the hook.** Later it can include a link to join the waitlist for that slot. An added field doesn't break clients.
- **Cancellation is one service method.** Freeing a slot is where "offer it to the next on the waitlist" plugs in.
- **No version bump is needed.** Every change is additive: new enum values, new optional fields, new endpoints such as `POST /api/bookings/{id}/waitlist`. A version bump would only be needed if an existing field changed meaning or a status code changed, and this design avoids both.

## 9. Known limitations (stated honestly)

- The legacy `POST`/`PUT /api/reservations` still allow double-booking and duplicates. Fixing them would break the existing contract. New bookings do check against them.
- Idempotency keys live in memory and are lost on restart. A real deployment would use a database with a unique constraint on the key and a 24-hour expiry.
- There's no authentication, so keys aren't scoped per client.
- Concurrency is handled with one in-process write lock, which only works for a single instance and serialises all creates. That's fine for one restaurant; a database unique constraint would replace it at scale.
- Malformed JSON and bad path ids on the **original** endpoints still return an empty 400 body, as inherited. The new endpoints return `ApiError` for these cases through a second advice, `BookingRequestErrorHandler`, limited to the new controllers. It uses the same shape and the same builder, so there is still only one error format. A test pins the old behaviour.

## 10. One improvement beyond the brief

`GET /api/tables/{id}/availability?date=2026-12-24` returns the free sittings for that table and day. The app can show only free times, so diners hit far fewer 409s and the restaurant loses fewer bookings to frustration. It's read-only and a new route, so nothing existing changes.

## 11. Test plan (summary; details in TESTING.md)

- Happy path: 201 + `Location`, and GET returns it.
- 400: invalid fields (with `fields` detail), missing key, malformed JSON, party too large.
- 404: unknown table, unknown booking.
- 409: slot taken, including overlap with a legacy reservation.
- 422: same key with a different body.
- **Retry test:** same key + same body twice gives the same id, and the booking count only goes up by 1.
- Concurrency test: two threads with the same key give one booking.
- Cancellation keeps the record and adds a history event, and the freed slot can be booked again.
- All 13 shipped tests are run after every change.

## 12. Design rationale

**Why an Idempotency-Key header, not a duplicate-detection rule.** "Same table, same time, same name" can't tell a retry from a genuine second booking: two friends can book back-to-back tables under one name. Only the client knows whether two requests are the same attempt, so the client says so with a key. This is the same pattern Stripe and the IETF Idempotency-Key draft use, so app developers already know it. A retry gets exactly the response it missed, which means the app needs no special retry handling.

**Why check the key before the slot.** If the slot were checked first, a retry would collide with its own booking and return 409. The client would then think the booking failed when it actually succeeded, which is the worst outcome.

**Why one lock around check-and-save.** "Is the slot free?" followed by "save" is a race: two requests can both see the slot free. Holding one lock across the check and the write makes them a single step. The concurrency test fires 8 requests at once to prove only one wins.

**Why 409 for a taken slot, 422 for key reuse, and 400 for too many guests.** 409 means the request was fine but the restaurant's state blocks it: try another time. 422 means the client broke the idempotency contract, which is a bug for developers rather than a diner problem, and the IETF draft names 422 for it. A party too large for a table is wrong input whatever the state, so it gets 400 with the field named, like other validation errors.

**Why a new resource.** See §2: the original endpoints are a published contract.

**How the waitlist lands.** See §8. Every change is additive, so there's no `/v2`.
