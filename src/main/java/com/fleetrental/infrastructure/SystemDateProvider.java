package com.fleetrental.infrastructure;

import com.fleetrental.domain.*;

import java.time.LocalDate;

public final class SystemDateProvider implements DateProvider {
    @Override
    public LocalDate today() { return LocalDate.now(); }
}
