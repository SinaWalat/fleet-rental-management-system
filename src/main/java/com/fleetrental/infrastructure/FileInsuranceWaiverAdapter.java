package com.fleetrental.infrastructure;

import com.fleetrental.domain.InsuranceWaiverRecord;
import com.fleetrental.domain.InsuranceWaiverRegister;
import com.fleetrental.domain.RentalPeriod;
import com.fleetrental.domain.WaiverCheckResult;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public final class FileInsuranceWaiverAdapter implements InsuranceWaiverRegister {
    private final Path registerPath;

    public FileInsuranceWaiverAdapter(Path registerPath) {
        this.registerPath = Objects.requireNonNull(registerPath, "registerPath must not be null");
    }

    @Override
    public WaiverCheckResult verifyWaiver(String driverId, String vehicleClass, RentalPeriod period) {
        final List<String> lines;
        try {
            lines = Files.readAllLines(registerPath, StandardCharsets.UTF_8);
        } catch (IOException ex) {
            return WaiverCheckResult.registerUnavailable(ex.getClass().getSimpleName() + ": " + registerPath.getFileName());
        }

        List<InsuranceWaiverRecord> parsed = new ArrayList<>();
        for (int i = 0; i < lines.size(); i++) {
            String raw = lines.get(i).trim();
            if (raw.isEmpty() || raw.startsWith("#")) {
                continue;
            }
            if (i == 0 && raw.toLowerCase().startsWith("driverid")) {
                continue;
            }
            String delimiter = raw.contains("\t") ? "\t" : ",";
            String[] cols = raw.split(delimiter, -1);
            if (cols.length != 5) {
                return WaiverCheckResult.registerCorrupted("Line " + (i + 1) + " expected 5 columns: " + raw);
            }
            String recDriver = cols[0].trim();
            String recClass = cols[1].trim();
            String recStatus = cols[4].trim().toUpperCase();
            if (recDriver.isEmpty() || recClass.isEmpty()
                || (!"ACTIVE".equals(recStatus) && !"REVOKED".equals(recStatus))) {
                return WaiverCheckResult.registerCorrupted("Line " + (i + 1) + " invalid fields: " + raw);
            }
            final LocalDate from;
            final LocalDate to;
            try {
                from = LocalDate.parse(cols[2].trim());
                to = LocalDate.parse(cols[3].trim());
            } catch (DateTimeParseException ex) {
                return WaiverCheckResult.registerCorrupted("Line " + (i + 1) + " invalid ISO date: " + raw);
            }
            if (to.isBefore(from)) {
                return WaiverCheckResult.registerCorrupted("Line " + (i + 1) + " validTo before validFrom: " + raw);
            }
            parsed.add(new InsuranceWaiverRecord(recDriver, recClass, from, to, recStatus));
        }

        InsuranceWaiverRecord expiredMatch = null;
        InsuranceWaiverRecord revokedMatch = null;

        for (InsuranceWaiverRecord rec : parsed) {
            if (rec.getDriverId().equals(driverId) && rec.getVehicleClass().equalsIgnoreCase(vehicleClass)) {
                if ("REVOKED".equals(rec.getStatus())) {
                    revokedMatch = rec;
                } else if (rec.coversPeriod(period)) {
                    return WaiverCheckResult.approved(rec);
                } else {
                    expiredMatch = rec;
                }
            }
        }

        if (revokedMatch != null) {
            return WaiverCheckResult.revoked(revokedMatch);
        }
        if (expiredMatch != null) {
            return WaiverCheckResult.expired(expiredMatch);
        }
        return WaiverCheckResult.notFound(driverId, vehicleClass);
    }
}
