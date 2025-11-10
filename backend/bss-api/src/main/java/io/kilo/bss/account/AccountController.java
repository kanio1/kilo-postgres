package io.kilo.bss.account;

import io.kilo.bss.account.Account.Status;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.UUID;

/**
 * Account API:
 * - GET /api/accounts/me - resolve account from JWT (Keycloak user) and return its data
 * - Admin CRUD for accounts
 */
@RestController
@RequestMapping("/api/accounts")
@RequiredArgsConstructor
@Validated
public class AccountController {

    private final AccountService accountService;

    // --- Me endpoint ---

    @GetMapping("/me")
    public AccountResponse me(@AuthenticationPrincipal Jwt jwt) {
        String externalId = extractExternalId(jwt);
        Account account = accountService.getByExternalId(externalId);
        return AccountResponse.from(account);
    }

    // --- Admin endpoints ---

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('BSS_ADMIN')")
    public AccountResponse create(@Valid @RequestBody CreateAccountRequest request) {
        Account account = accountService.createAccount(
                request.externalId(),
                request.accountTypeCode(),
                request.metadata()
        );
        return AccountResponse.from(account);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('BSS_ADMIN','BSS_OPERATOR')")
    public AccountResponse getById(@PathVariable UUID id) {
        return AccountResponse.from(accountService.getById(id));
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasRole('BSS_ADMIN')")
    public AccountResponse changeStatus(@PathVariable UUID id,
                                        @Valid @RequestBody ChangeStatusRequest request) {
        Account updated = accountService.changeStatus(id, request.status());
        return AccountResponse.from(updated);
    }

    @PatchMapping("/{id}/type")
    @PreAuthorize("hasRole('BSS_ADMIN')")
    public AccountResponse changeType(@PathVariable UUID id,
                                      @Valid @RequestBody ChangeTypeRequest request) {
        Account updated = accountService.changeAccountType(id, request.accountTypeCode());
        return AccountResponse.from(updated);
    }

    @PatchMapping("/{id}/metadata")
    @PreAuthorize("hasRole('BSS_ADMIN')")
    public AccountResponse updateMetadata(@PathVariable UUID id,
                                          @Valid @RequestBody UpdateMetadataRequest request) {
        Account updated = accountService.updateMetadata(id, request.metadata());
        return AccountResponse.from(updated);
    }

    // --- Helpers ---

    private String extractExternalId(Jwt jwt) {
        if (jwt == null) {
            throw new IllegalStateException("Missing JWT principal");
        }
        // Default for Keycloak: subject (sub) claim is stable user identifier
        String sub = jwt.getSubject();
        if (sub == null || sub.isBlank()) {
            throw new IllegalStateException("JWT subject (sub) is missing");
        }
        return sub;
    }

    // --- DTOs ---

    public record AccountResponse(
            UUID id,
            String externalId,
            String accountTypeCode,
            Status status,
            Map<String, Object> metadata
    ) {
        public static AccountResponse from(Account account) {
            return new AccountResponse(
                    account.getId(),
                    account.getExternalId(),
                    account.getAccountType().getCode(),
                    account.getStatus(),
                    account.getMetadata()
            );
        }
    }

    public record CreateAccountRequest(
            @NotBlank String externalId,
            @NotBlank String accountTypeCode,
            Map<String, Object> metadata
    ) {
    }

    public record ChangeStatusRequest(
            @NotNull Status status
    ) {
    }

    public record ChangeTypeRequest(
            @NotBlank String accountTypeCode
    ) {
    }

    public record UpdateMetadataRequest(
            @NotNull Map<String, Object> metadata
    ) {
    }
}