package com.selassies.table.config;

import java.time.Duration;
import java.time.LocalTime;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Opening rules for bookings, read from the {@code booking.*} properties.
 *
 * @param sittingLength how long one booking holds its table
 * @param firstSitting  earliest time a sitting may start
 * @param lastSitting   latest time a sitting may start
 * @param slotInterval  spacing of the start times offered by the availability endpoint
 */
@ConfigurationProperties(prefix = "booking")
public record BookingProperties(
        Duration sittingLength,
        LocalTime firstSitting,
        LocalTime lastSitting,
        Duration slotInterval) {
}
