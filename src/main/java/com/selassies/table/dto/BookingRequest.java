package com.selassies.table.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.time.LocalTime;

/**
 * Body of {@code POST /api/bookings}.
 */
@Schema(description = "A request to reserve a table for one sitting")
public record BookingRequest(
        @Schema(example = "3")
        @NotNull Long tableId,

        @Schema(example = "2026-12-24")
        @NotNull @FutureOrPresent LocalDate date,

        @Schema(type = "string", example = "19:30")
        @NotNull LocalTime time,

        @Schema(example = "3")
        @Min(1) @Max(MAX_PARTY_SIZE) int partySize,

        @Schema(example = "Yaa Boateng")
        @NotBlank @Size(max = MAX_NAME_LENGTH) String guestName,

        @Schema(example = "0209988776")
        @NotBlank @Pattern(regexp = PHONE_PATTERN, message = "must be 7 to 20 digits, "
                + "optionally starting with +") String phone) {

    public static final int MAX_PARTY_SIZE = 20;
    public static final int MAX_NAME_LENGTH = 100;
    public static final String PHONE_PATTERN = "\\+?[0-9]{7,20}";
}
