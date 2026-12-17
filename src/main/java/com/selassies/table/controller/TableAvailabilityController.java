package com.selassies.table.controller;

import com.selassies.table.dto.AvailabilityResponse;
import com.selassies.table.service.AvailabilityService;
import com.selassies.table.web.ApiErrorResponses;
import com.selassies.table.web.GlobalExceptionHandler.ApiError;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Shows which sittings are still free, so the app can offer only times that will succeed.
 */
@Tag(name = "Bookings")
@RestController
@RequestMapping("/api/tables")
public class TableAvailabilityController {

    private final AvailabilityService service;

    public TableAvailabilityController(AvailabilityService service) {
        this.service = service;
    }

    /**
     * Lists the free sittings at a table on a date.
     */
    @Operation(summary = "List the free sittings at a table on a date")
    @ApiResponse(responseCode = "200", description = "The free start times")
    @ApiResponse(responseCode = "400", description = ApiErrorResponses.BAD_REQUEST,
            content = @Content(schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "404", description = ApiErrorResponses.NOT_FOUND,
            content = @Content(schema = @Schema(implementation = ApiError.class)))
    @GetMapping("/{id}/availability")
    public AvailabilityResponse availability(
            @PathVariable Long id,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return service.availability(id, date);
    }
}
