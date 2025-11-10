package io.kilo.bss.servicedefinition;

import java.util.UUID;

/**
 * Wyjątki domenowe dla ServiceDefinition.
 */
public final class ServiceDefinitionExceptions {

    private ServiceDefinitionExceptions() {
    }

    public static class NotFoundException extends RuntimeException {
        public NotFoundException(UUID id) {
            super("ServiceDefinition not found for id=" + id);
        }
    }

    public static class DuplicateCodeException extends RuntimeException {
        public DuplicateCodeException(String code) {
            super("ServiceDefinition with code=" + code + " already exists");
        }
    }

    public static class ValidationException extends RuntimeException {
        public ValidationException(String message) {
            super(message);
        }
    }
}