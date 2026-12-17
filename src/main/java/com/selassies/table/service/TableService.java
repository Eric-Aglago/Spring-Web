package com.selassies.table.service;

import com.selassies.table.dto.TableRequest;
import com.selassies.table.dto.TableResponse;
import com.selassies.table.exception.NotFoundException;
import com.selassies.table.model.DiningTable;
import com.selassies.table.repository.DiningTableRepository;
import java.util.List;
import org.springframework.stereotype.Service;

/**
 * Business operations on the restaurant's dining tables.
 */
@Service
public class TableService {

    private final DiningTableRepository tables;

    public TableService(DiningTableRepository tables) {
        this.tables = tables;
    }

    /**
     * Lists all tables.
     */
    public List<TableResponse> list() {
        return tables.findAll().stream()
                .map(this::toResponse)
                .toList();
    }

    /**
     * Returns one table.
     *
     * @throws NotFoundException when the table does not exist
     */
    public TableResponse get(Long id) {
        return toResponse(find(id));
    }

    /**
     * Adds a table.
     */
    public TableResponse create(TableRequest request) {
        DiningTable table = new DiningTable(null, request.label(), request.seats(),
                request.area());
        return toResponse(tables.save(table));
    }

    /**
     * Replaces a table's details.
     *
     * @throws NotFoundException when the table does not exist
     */
    public TableResponse update(Long id, TableRequest request) {
        find(id);
        DiningTable table = new DiningTable(id, request.label(), request.seats(),
                request.area());
        return toResponse(tables.save(table));
    }

    /**
     * Removes a table.
     *
     * @throws NotFoundException when the table does not exist
     */
    public void delete(Long id) {
        find(id);
        tables.deleteById(id);
    }

    private DiningTable find(Long id) {
        return tables.findById(id)
                .orElseThrow(() -> new NotFoundException("Table " + id + " not found"));
    }

    private TableResponse toResponse(DiningTable table) {
        return new TableResponse(table.getId(), table.getLabel(), table.getSeats(),
                table.getArea());
    }
}
