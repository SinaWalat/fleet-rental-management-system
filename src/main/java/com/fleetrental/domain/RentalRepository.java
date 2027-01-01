package com.fleetrental.domain;

import java.util.List;
import java.util.Optional;

public interface RentalRepository {
    Optional<RentalRecord> findConflict(String vehicleId, RentalPeriod period);
    long countActiveByCustomer(String customerId);
    String nextRentalId();
    void save(RentalRecord record);
    List<RentalRecord> findAllSnapshot();
}
