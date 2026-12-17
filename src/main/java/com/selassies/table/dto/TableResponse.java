package com.selassies.table.dto;

/**
 * A dining table as returned to clients.
 */
public record TableResponse(Long id, String label, int seats, String area) {
}
