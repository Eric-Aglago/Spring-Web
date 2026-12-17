package com.selassies.table.controller;

import com.selassies.table.dto.ReservationRequest;
import com.selassies.table.dto.ReservationResponse;
import com.selassies.table.service.ReservationService;
import com.selassies.table.web.ApiErrorResponses;
import com.selassies.table.web.GlobalExceptionHandler.ApiError;
import io.swagger.v3.oas.annotations.Operation;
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
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

/**
 * The original reservation endpoints, kept unchanged because the booking app depends on
 * them. They are not retry-safe; new clients should use {@code /api/bookings}.
 */
@Tag(name = "Reservations (original)",
        description = "Not retry-safe. New clients should use /api/bookings.")
@RestController
@RequestMapping("/api/reservations")
public class ReservationController {

    private final ReservationService service;

    public ReservationController(ReservationService service) {
        this.service = service;
    }

    /**
     * Lists reservations, optionally for one date.
     */
    @Operation(summary = "List reservations, optionally for one date")
    @ApiResponse(responseCode = "200", description = "The reservations")
    @ApiResponse(responseCode = "400", description = ApiErrorResponses.BAD_REQUEST,
            content = @Content(schema = @Schema(implementation = ApiError.class)))
    @GetMapping
    public List<ReservationResponse> list(
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return service.list(date);
    }

    /**
     * Returns one reservation.
     */
    @Operation(summary = "Fetch one reservation")
    @ApiResponse(responseCode = "200", description = "The reservation")
    @ApiResponse(responseCode = "404", description = ApiErrorResponses.NOT_FOUND,
            content = @Content(schema = @Schema(implementation = ApiError.class)))
    @GetMapping("/{id}")
    public ReservationResponse get(@PathVariable Long id) {
        return service.get(id);
    }

    /**
     * Stores a reservation and points to it with Location.
     */
    @Operation(summary = "Make a reservation (not retry-safe)")
    @ApiResponse(responseCode = "201", description = "Created; Location points to it")
    @ApiResponse(responseCode = "400", description = ApiErrorResponses.BAD_REQUEST,
            content = @Content(schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "404", description = ApiErrorResponses.NOT_FOUND,
            content = @Content(schema = @Schema(implementation = ApiError.class)))
    @PostMapping
    public ResponseEntity<ReservationResponse> create(
            @Valid @RequestBody ReservationRequest request) {
        ReservationResponse created = service.create(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(created.id())
                .toUri();
        return ResponseEntity.created(location).body(created);
    }

    /**
     * Replaces a reservation's details.
     */
    @Operation(summary = "Change a reservation")
    @ApiResponse(responseCode = "200", description = "The updated reservation")
    @ApiResponse(responseCode = "400", description = ApiErrorResponses.BAD_REQUEST,
            content = @Content(schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "404", description = ApiErrorResponses.NOT_FOUND,
            content = @Content(schema = @Schema(implementation = ApiError.class)))
    @PutMapping("/{id}")
    public ReservationResponse update(@PathVariable Long id,
            @Valid @RequestBody ReservationRequest request) {
        return service.update(id, request);
    }

    /**
     * Removes a reservation.
     */
    @Operation(summary = "Cancel a reservation")
    @ApiResponse(responseCode = "204", description = "Removed")
    @ApiResponse(responseCode = "404", description = ApiErrorResponses.NOT_FOUND,
            content = @Content(schema = @Schema(implementation = ApiError.class)))
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
