package com.selassies.table.service;

import com.selassies.table.dto.ReservationRequest;
import com.selassies.table.dto.ReservationResponse;
import com.selassies.table.exception.NotFoundException;
import com.selassies.table.model.Reservation;
import com.selassies.table.repository.DiningTableRepository;
import com.selassies.table.repository.ReservationRepository;
import java.time.LocalDate;
import java.util.List;
import org.springframework.stereotype.Service;

/**
 * Business operations behind the original {@code /api/reservations} endpoints. Their
 * behaviour is a published contract and is kept exactly as inherited; new clients should
 * use the retry-safe {@link BookingService} instead.
 */
@Service
public class ReservationService {

    private final ReservationRepository reservations;
    private final DiningTableRepository tables;

    public ReservationService(ReservationRepository reservations, DiningTableRepository tables) {
        this.reservations = reservations;
        this.tables = tables;
    }

    /**
     * Lists all reservations, or only those on the given date when one is given.
     */
    public List<ReservationResponse> list(LocalDate date) {
        List<Reservation> found = date == null
                ? reservations.findAll()
                : reservations.findByDate(date);
        return found.stream()
                .map(this::toResponse)
                .toList();
    }

    /**
     * Returns one reservation.
     *
     * @throws NotFoundException when the reservation does not exist
     */
    public ReservationResponse get(Long id) {
        return toResponse(find(id));
    }

    /**
     * Stores a new reservation.
     *
     * @throws NotFoundException when the table does not exist
     */
    public ReservationResponse create(ReservationRequest request) {
        requireTable(request.tableId());
        return toResponse(reservations.save(toReservation(null, request)));
    }

    /**
     * Replaces a reservation's details.
     *
     * @throws NotFoundException when the reservation or the table does not exist
     */
    public ReservationResponse update(Long id, ReservationRequest request) {
        find(id);
        requireTable(request.tableId());
        return toResponse(reservations.save(toReservation(id, request)));
    }

    /**
     * Removes a reservation.
     *
     * @throws NotFoundException when the reservation does not exist
     */
    public void delete(Long id) {
        find(id);
        reservations.deleteById(id);
    }

    private Reservation find(Long id) {
        return reservations.findById(id)
                .orElseThrow(() -> new NotFoundException("Reservation " + id + " not found"));
    }

    private void requireTable(Long tableId) {
        if (!tables.existsById(tableId)) {
            throw new NotFoundException("Table " + tableId + " not found");
        }
    }

    private Reservation toReservation(Long id, ReservationRequest request) {
        return new Reservation(id, request.tableId(), request.date(), request.time(),
                request.partySize(), request.guestName(), request.phone());
    }

    private ReservationResponse toResponse(Reservation reservation) {
        return new ReservationResponse(reservation.getId(), reservation.getTableId(),
                reservation.getDate(), reservation.getTime(), reservation.getPartySize(),
                reservation.getGuestName(), reservation.getPhone());
    }
}
