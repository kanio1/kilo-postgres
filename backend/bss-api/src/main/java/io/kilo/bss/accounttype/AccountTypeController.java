package io.kilo.bss.accounttype;

import io.kilo.bss.accounttype.AccountTypeDto.AccountTypeRequest;
import io.kilo.bss.accounttype.AccountTypeDto.AccountTypeResponse;
import io.kilo.bss.accounttype.exception.AccountTypeExceptions.AccountTypeInUseException;
import io.kilo.bss.accounttype.exception.AccountTypeExceptions.AccountTypeNotFoundException;
import io.kilo.bss.accounttype.exception.AccountTypeExceptions.DuplicateAccountTypeCodeException;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;
import java.util.UUID;

/**
 * REST API dla AccountType - realizuje część zadań SPRINT 1.
 * Zaprojektowane tak, aby:
 * - mieć czytelny kontrakt pod testy API (happy path + błędy domenowe),
 * - pokazać użycie ról (BSS_ADMIN) oraz walidacji.
 */
@RestController
@RequestMapping("/api/account-types")
public class AccountTypeController {

    private final AccountTypeService service;
    private final AccountTypeDtoMapper mapper;

    public AccountTypeController(AccountTypeService service, AccountTypeDtoMapper mapper) {
        this.service = service;
        this.mapper = mapper;
    }

    @GetMapping
    @PreAuthorize("hasRole('BSS_ADMIN')")
    public List<AccountTypeResponse> getAll() {
        return mapper.toResponseList(service.getAll());
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasRole('BSS_ADMIN')")
    public AccountTypeResponse getById(@PathVariable UUID id) {
        return mapper.toResponse(service.getById(id));
    }

    @PostMapping
    @PreAuthorize("hasRole('BSS_ADMIN')")
    public ResponseEntity<AccountTypeResponse> create(@RequestBody @Valid AccountTypeRequest request) {
        var created = service.create(request.code(), request.description());
        var body = mapper.toResponse(created);
        return ResponseEntity
                .created(URI.create("/api/account-types/" + body.id()))
                .body(body);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('BSS_ADMIN')")
    public AccountTypeResponse update(@PathVariable UUID id,
                                      @RequestBody @Valid AccountTypeRequest request) {
        var updated = service.update(id, request.description());
        return mapper.toResponse(updated);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('BSS_ADMIN')")
    public ResponseEntity<Void> delete(@PathVariable UUID id,
                                       @RequestParam(name = "inUse", defaultValue = "false") boolean inUse) {
        service.delete(id, inUse);
        return ResponseEntity.noContent().build();
    }

    // --- Handlers domenowych wyjątków (pod testy API) ---

    @ExceptionHandler(AccountTypeNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleNotFound(AccountTypeNotFoundException ex) {
        ErrorResponse body = ErrorResponse.create(ex, HttpStatus.NOT_FOUND, ex.getMessage());
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(body);
    }

    @ExceptionHandler(DuplicateAccountTypeCodeException.class)
    public ResponseEntity<ErrorResponse> handleDuplicate(DuplicateAccountTypeCodeException ex) {
        ErrorResponse body = ErrorResponse.create(ex, HttpStatus.CONFLICT, ex.getMessage());
        return ResponseEntity.status(HttpStatus.CONFLICT).body(body);
    }

    @ExceptionHandler(AccountTypeInUseException.class)
    public ResponseEntity<ErrorResponse> handleInUse(AccountTypeInUseException ex) {
        ErrorResponse body = ErrorResponse.create(ex, HttpStatus.BAD_REQUEST, ex.getMessage());
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(body);
    }
}