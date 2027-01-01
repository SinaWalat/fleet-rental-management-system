package com.fleetrental.infrastructure;

import com.fleetrental.domain.*;

public class LegacyServiceException extends RuntimeException {
    public LegacyServiceException(String message) {
        super(message);
    }
}
