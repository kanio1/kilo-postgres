package io.kilo.bss.accounttype.exception;

/**
 * Zbiorczy plik z wyjątkami domenowymi dla modułu AccountType.
 * Dzięki temu na potrzeby nauki testów masz jedno miejsce z typami błędów,
 * które będziemy łapać w testach unit/integration/API.
 */
public final class AccountTypeExceptions {

    private AccountTypeExceptions() {
        // utility holder
    }

    public static class AccountTypeNotFoundException extends RuntimeException {
        public AccountTypeNotFoundException(String message) {
            super(message);
        }
    }

    public static class DuplicateAccountTypeCodeException extends RuntimeException {
        public DuplicateAccountTypeCodeException(String message) {
            super(message);
        }
    }

    public static class AccountTypeInUseException extends RuntimeException {
        public AccountTypeInUseException(String message) {
            super(message);
        }
    }
}