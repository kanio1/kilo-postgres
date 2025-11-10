package io.kilo.bss.pricing;

import java.util.UUID;

/**
 * Wyjątki domenowe dla PriceList i PriceListItem.
 */
public final class PriceListExceptions {

    private PriceListExceptions() {
    }

    public static class NotFoundException extends RuntimeException {
        public NotFoundException(UUID id) {
            super("PriceList not found for id=" + id);
        }
    }

    public static class ItemNotFoundException extends RuntimeException {
        public ItemNotFoundException(UUID id) {
            super("PriceListItem not found for id=" + id);
        }
    }

    public static class ValidationException extends RuntimeException {
        public ValidationException(String message) {
            super(message);
        }
    }
}