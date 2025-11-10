package io.kilo.bss.accounttype;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.UUID;

/**
 * DTO request/response pod AccountType.
 * Prosty, czytelny kontrakt do nauki testów walidacji i mapowania.
 */
public final class AccountTypeDto {

    private AccountTypeDto() {
    }

    public record AccountTypeRequest(
            @NotBlank
            @Size(max = 64)
            String code,
            @NotBlank
            @Size(max = 255)
            String description
    ) {
    }

    public record AccountTypeResponse(
            UUID id,
            String code,
            String description
    ) {
        public static AccountTypeResponse fromEntity(AccountType entity) {
            return new AccountTypeResponse(entity.getId(), entity.getCode(), entity.getDescription());
        }
    }
}