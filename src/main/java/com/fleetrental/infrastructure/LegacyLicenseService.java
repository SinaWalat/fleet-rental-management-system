package com.fleetrental.infrastructure;

import com.fleetrental.domain.*;

public interface LegacyLicenseService {
    String fetchRawDriverRecord(String driverId);
}
