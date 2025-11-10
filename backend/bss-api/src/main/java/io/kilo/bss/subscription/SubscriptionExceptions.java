package io.kilo.bss.subscription;

import io.kilo.bss.subscription.Subscription.Status;

import java.util.UUID;

/**
 * Wyjątki domenowe dla Subscription.
 */
public final class SubscriptionExceptions {

    private SubscriptionExceptions() {
    }

    public static class NotFoundException extends RuntimeException {
        public NotFoundException(UUID id) {
            super("Subscription not found for id=" + id);
        }
    }

    public static class ValidationException extends RuntimeException {
        public ValidationException(String message) {
            super(message);
        }
    }

    public static class InvalidTransitionException extends RuntimeException {
        public InvalidTransitionException(Status from, Status to) {
            super("Invalid subscription status transition from " + from + " to " + to);
        }
    }
}