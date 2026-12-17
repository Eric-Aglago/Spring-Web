# Testing note

Run everything with `mvn test`. The result at hand-over: **43 tests, 0 failures**.

## What is covered

| Suite | Tests | What it proves |
|---|---|---|
| `TableApiTest` (shipped, unchanged) | 5 | The original table endpoints behave as before |
| `ReservationApiTest` (shipped, unchanged) | 8 | The original reservation endpoints behave as before |
| `booking/BookingApiTest` | 21 | Happy path (201 + Location + history, phone not leaked); **retry with the same key returns the same booking and the count stays at 1**; same key with a different body gives 422 and creates nothing; overlapping sitting gives 409 with a clear message; back-to-back sittings are allowed; clash with an original reservation gives 409; unknown table/booking gives 404; invalid fields, past date, party too large, time outside hours, missing or over-long key, malformed JSON and a non-numeric id all give 400 in the `ApiError` shape; list filters; cancellation keeps the record, is idempotent and frees the slot |
| `booking/BookingConcurrencyTest` | 2 | 8 threads sending the **same key at once** create 1 booking; 8 threads with different keys for one sitting give 1 booking and 7 conflicts |
| `booking/AvailabilityApiTest` | 4 | Free sittings on an empty day; overlapping sittings left out; 404; missing date gives 400 |
| `booking/OriginalEndpointsUnchangedTest` | 2 | Malformed JSON and a non-numeric id on the original endpoints still give the inherited empty 400 |
| `booking/OpenApiContractTest` | 1 | The OpenAPI document lists 201/400/404/409/422 for creating a booking, and the `ApiError` schema |

## What is not covered (honestly)

- **Restarts.** Everything is in memory, so after a restart a retried key is unknown and would create a new booking. A real store would need a persistent key table with a unique constraint.
- **Key expiry.** Keys are kept forever. There is no test or code for a time-to-live.
- **Multiple instances.** The lock is in-process. Two app instances would need a database constraint, and that isn't tested.
- **Timezones and "today".** `@FutureOrPresent` uses the server's clock. Bookings made close to midnight in another timezone aren't tested.
- **Unit tests per class.** These tests run through the full Spring context and the HTTP layer. There are no isolated unit tests for `AvailabilityService`'s overlap maths, so the standard's 100% coverage target isn't measured. Adding JaCoCo would show the gap.
- **The original endpoints' known gaps** (double booking via `/api/reservations`) are not tested, because fixing them would change their contract.
- **Load.** There's no performance or soak testing.
