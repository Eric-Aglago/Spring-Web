package com.selassies.table.controller;

import com.selassies.table.dto.BookingRequest;
import com.selassies.table.dto.BookingResponse;
import com.selassies.table.service.BookingResult;
import com.selassies.table.service.BookingService;
import com.selassies.table.web.ApiErrorResponses;
import com.selassies.table.web.GlobalExceptionHandler.ApiError;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.headers.Header;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

/**
 * HTTP endpoints for retry-safe bookings. Only translates between HTTP and the service;
 * every business rule lives in {@link BookingService}.
 */
@Tag(name = "Bookings", description = "Reserve a table safely, even when the client retries")
@RestController
@RequestMapping("/api/bookings")
public class BookingController {

    static final String IDEMPOTENCY_KEY = "Idempotency-Key";
    static final String REPLAYED = "Idempotent-Replayed";

    private final BookingService service;

    public BookingController(BookingService service) {
        this.service = service;
    }

    /**
     * Reserves a table, or replays the original booking for a retried key.
     */
    @Operation(summary = "Reserve a table",
            description = "Send a new Idempotency-Key (for example a UUID) per booking attempt "
                    + "and reuse it on retries. A retry returns the original booking and "
                    + "creates nothing.")
    @ApiResponse(responseCode = "201",
            description = "Booked; on a retry, the original booking is returned unchanged",
            headers = {
                @Header(name = "Location", description = "URI of the booking"),
                @Header(name = REPLAYED, description = "true when this answered a retry")
            })
    @ApiResponse(responseCode = "400", description = ApiErrorResponses.BAD_REQUEST,
            content = @Content(schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "404", description = ApiErrorResponses.NOT_FOUND,
            content = @Content(schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "409", description = ApiErrorResponses.CONFLICT,
            content = @Content(schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "422", description = ApiErrorResponses.KEY_REUSED,
            content = @Content(schema = @Schema(implementation = ApiError.class)))
    @PostMapping
    public ResponseEntity<BookingResponse> create(
            @Parameter(description = "Client-generated key, 1 to 64 characters, "
                    + "the same on every retry of one booking attempt", required = true)
            @RequestHeader(IDEMPOTENCY_KEY) String idempotencyKey,
            @Valid @RequestBody BookingRequest request) {
        BookingResult result = service.create(idempotencyKey, request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(result.booking().id())
                .toUri();
        ResponseEntity.BodyBuilder response = ResponseEntity.created(location);
        if (result.replayed()) {
            response.header(REPLAYED, "true");
        }
        return response.body(result.booking());
    }

    /**
     * Returns one booking with its history.
     */
    @Operation(summary = "Fetch one booking with its history")
    @ApiResponse(responseCode = "200", description = "The booking")
    @ApiResponse(responseCode = "404", description = ApiErrorResponses.NOT_FOUND,
            content = @Content(schema = @Schema(implementation = ApiError.class)))
    @GetMapping("/{id}")
    public BookingResponse get(@PathVariable Long id) {
        return service.get(id);
    }

    /**
     * Lists bookings, optionally narrowed by date and table.
     */
    @Operation(summary = "List bookings, optionally for one date and/or table")
    @ApiResponse(responseCode = "200", description = "The bookings, cancelled ones included")
    @ApiResponse(responseCode = "400", description = ApiErrorResponses.BAD_REQUEST,
            content = @Content(schema = @Schema(implementation = ApiError.class)))
    @GetMapping
    public List<BookingResponse> list(
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false) Long tableId) {
        return service.list(date, tableId);
    }

    /**
     * Cancels a booking, keeping its record.
     */
    @Operation(summary = "Cancel a booking",
            description = "The booking is kept with status CANCELLED and a history entry. "
                    + "Cancelling again returns the same result.")
    @ApiResponse(responseCode = "200", description = "The cancelled booking")
    @ApiResponse(responseCode = "404", description = ApiErrorResponses.NOT_FOUND,
            content = @Content(schema = @Schema(implementation = ApiError.class)))
    @PostMapping("/{id}/cancellation")
    public BookingResponse cancel(@PathVariable Long id) {
        return service.cancel(id);
    }
}
