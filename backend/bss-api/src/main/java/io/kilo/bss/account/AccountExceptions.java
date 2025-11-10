package io.kilo.bss.account;

import java.util.UUID;

/**
 * Domain-level exceptions for Account aggregate.
 */
public final class AccountExceptions {

    private AccountExceptions() {
    }

    public static class AccountNotFoundException extends RuntimeException {
        public AccountNotFoundException(UUID id) {
            super("Account not found for id=" + id);
        }
    }

    public static class AccountNotFoundByExternalIdException extends RuntimeException {
        public AccountNotFoundByExternalIdException(String externalId) {
            super("Account not found for externalId=" + externalId);
        }
    }

    public static class DuplicateExternalIdException extends RuntimeException {
        public DuplicateExternalIdException(String externalId) {
            super("Account with externalId=" + externalId + " already exists");
        }
    }
}