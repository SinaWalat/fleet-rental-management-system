package com.fleetrental.infrastructure;

import com.fleetrental.domain.*;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public final class InMemoryRentalRepository implements RentalRepository {
    private final List<RentalRecord> records = new ArrayList<>();
    private int nextSequence = 1;

    @Override
    public Optional<RentalRecord> findConflict(String vehicleId, RentalPeriod period) {
        return records.stream().filter(r -> r.overlaps(vehicleId, period)).findFirst();
    }

    @Override
    public long countActiveByCustomer(String customerId) {
        return records.stream().filter(r -> r.getCustomerId().equals(customerId)).count();
    }

    @Override
    public String nextRentalId() {
        return String.format("RNT-%04d", nextSequence++);
    }

    @Override
    public void save(RentalRecord record) {
        records.add(Objects.requireNonNull(record, "record must not be null"));
    }

    @Override
    public List<RentalRecord> findAllSnapshot() {
        return Collections.unmodifiableList(new ArrayList<>(records));
    }
}
