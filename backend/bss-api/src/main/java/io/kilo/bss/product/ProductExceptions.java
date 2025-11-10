package io.kilo.bss.product;

/**
 * Wyjątki domenowe dla Product.
 */
public final class ProductExceptions {

    private ProductExceptions() {
    }

    public static class ValidationException extends RuntimeException {
        public ValidationException(String message) {
            super(message);
        }
    }

    public static class NotFoundException extends RuntimeException {
        public NotFoundException(String codeOrId) {
            super("Product not found: " + codeOrId);
        }
    }

    public static class DuplicateCodeException extends RuntimeException {
        public DuplicateCodeException(String code) {
            super("Product with code=" + code + " already exists");
        }
    }
}