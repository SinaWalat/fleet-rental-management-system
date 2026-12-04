package com.fleetrental;

public enum CustomerTier {
    INDIVIDUAL(1, 7),
    CORPORATE(5, 30);

    private final int maxConcurrentRentals;
    private final int maxRentalDays;

    CustomerTier(int maxConcurrentRentals, int maxRentalDays) {
        this.maxConcurrentRentals = maxConcurrentRentals;
        this.maxRentalDays = maxRentalDays;
    }

    public int getMaxConcurrentRentals() {
        return maxConcurrentRentals;
    }

    public int getMaxRentalDays() {
        return maxRentalDays;
    }

    public boolean allowsDuration(long days) {
        return days >= 1 && days <= maxRentalDays;
    }

    public boolean allowsConcurrentCount(long currentActive) {
        return currentActive < maxConcurrentRentals;
    }
}
