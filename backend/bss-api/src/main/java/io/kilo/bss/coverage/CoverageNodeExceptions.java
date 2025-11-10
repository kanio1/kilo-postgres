package io.kilo.bss.coverage;

import java.util.UUID;

/**
 * Wyjątki domenowe dla logiki CoverageNode i powiązań coverage.
 */
public final class CoverageNodeExceptions {

    private CoverageNodeExceptions() {
    }

    public static class NotFoundException extends RuntimeException {
        public NotFoundException(UUID id) {
            super("CoverageNode not found for id=" + id);
        }
    }

    public static class ValidationException extends RuntimeException {
        public ValidationException(String message) {
            super(message);
        }
    }

    public static class AddressNotFoundException extends RuntimeException {
        public AddressNotFoundException(UUID id) {
            super("Address not found for id=" + id);
        }
    }

    public static class CustomerNotFoundException extends RuntimeException {
        public CustomerNotFoundException(UUID id) {
            super("Customer not found for id=" + id);
        }
    }
}