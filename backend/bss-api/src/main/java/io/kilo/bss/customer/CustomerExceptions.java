package io.kilo.bss.customer;

import java.util.UUID;

/**
 * Domain-level exceptions for Customer aggregate.
 */
public final class CustomerExceptions {

    private CustomerExceptions() {
    }

    public static class CustomerNotFoundException extends RuntimeException {
        public CustomerNotFoundException(UUID id) {
            super("Customer not found for id=" + id);
        }
    }

    public static class CustomerAlreadyExistsException extends RuntimeException {
        public CustomerAlreadyExistsException(String name) {
            super("Customer with name=" + name + " already exists");
        }
    }
}