package io.kilo.bss.accounttype;

import io.kilo.bss.accounttype.exception.AccountTypeExceptions.AccountTypeInUseException;
import io.kilo.bss.accounttype.exception.AccountTypeExceptions.AccountTypeNotFoundException;
import io.kilo.bss.accounttype.exception.AccountTypeExceptions.DuplicateAccountTypeCodeException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * SPRINT 1:
 * Testy jednostkowe dla AccountTypeService:
 * - happy path create/update/get
 * - walidacja unikalności code
 * - obsługa wyjątków domenowych (not found, in use)
 *
 * Ten plik jest wzorcem jak pisać testy do kolejnych modułów.
 */
public class AccountTypeServiceTest {

    private final AccountTypeRepository repository = mock(AccountTypeRepository.class);
    private final AccountTypeService service = new AccountTypeService(repository);

    @Test
    @DisplayName("getAll() zwraca listę z repozytorium")
    void shouldReturnAll() {
        when(repository.findAll()).thenReturn(List.of(
                new AccountType("ADMIN", "Admin"),
                new AccountType("OP", "Operator")
        ));

        var result = service.getAll();

        assertThat(result).hasSize(2);
        verify(repository).findAll();
    }

    @Test
    @DisplayName("getById() zwraca encję gdy istnieje")
    void shouldGetById() {
        UUID id = UUID.randomUUID();
        var entity = new AccountType("ADMIN", "Admin");
        when(repository.findById(id)).thenReturn(Optional.of(entity));

        var result = service.getById(id);

        assertThat(result).isEqualTo(entity);
    }

    @Test
    @DisplayName("getById() rzuca AccountTypeNotFoundException gdy brak encji")
    void shouldThrowNotFoundOnMissingId() {
        UUID id = UUID.randomUUID();
        when(repository.findById(id)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getById(id))
                .isInstanceOf(AccountTypeNotFoundException.class)
                .hasMessageContaining("not found");
    }

    @Test
    @DisplayName("create() tworzy nowy typ konta gdy code jest unikalny")
    void shouldCreateWhenCodeUnique() {
        when(repository.existsByCode("ADMIN")).thenReturn(false);
        when(repository.save(any(AccountType.class)))
                .thenAnswer(invocation -> invocation.getArgument(0, AccountType.class));

        var result = service.create("ADMIN", "Administrator");

        assertThat(result.getCode()).isEqualTo("ADMIN");
        assertThat(result.getDescription()).isEqualTo("Administrator");
        verify(repository).existsByCode("ADMIN");
        verify(repository).save(any(AccountType.class));
    }

    @Test
    @DisplayName("create() rzuca DuplicateAccountTypeCodeException gdy code istnieje")
    void shouldFailOnDuplicateCode() {
        when(repository.existsByCode("ADMIN")).thenReturn(true);

        assertThatThrownBy(() -> service.create("ADMIN", "Administrator"))
                .isInstanceOf(DuplicateAccountTypeCodeException.class)
                .hasMessageContaining("already exists");
    }

    @Test
    @DisplayName("update() zmienia description istniejącego typu")
    void shouldUpdateDescription() {
        UUID id = UUID.randomUUID();
        var entity = new AccountType("ADMIN", "Old");
        when(repository.findById(id)).thenReturn(Optional.of(entity));
        when(repository.save(entity)).thenReturn(entity);

        var result = service.update(id, "New description");

        assertThat(result.getDescription()).isEqualTo("New description");
        verify(repository).save(entity);
    }

    @Test
    @DisplayName("delete() usuwa gdy nieużywany i istnieje")
    void shouldDeleteWhenNotInUseAndExists() {
        UUID id = UUID.randomUUID();
        when(repository.existsById(id)).thenReturn(true);

        service.delete(id, false);

        verify(repository).deleteById(id);
    }

    @Test
    @DisplayName("delete() rzuca AccountTypeInUseException gdy oznaczony jako inUse")
    void shouldFailDeleteWhenInUse() {
        UUID id = UUID.randomUUID();

        assertThatThrownBy(() -> service.delete(id, true))
                .isInstanceOf(AccountTypeInUseException.class)
                .hasMessageContaining("in use");
        verify(repository, never()).deleteById(any());
    }

    @Test
    @DisplayName("delete() rzuca AccountTypeNotFoundException gdy nie istnieje")
    void shouldFailDeleteWhenNotFound() {
        UUID id = UUID.randomUUID();
        when(repository.existsById(id)).thenReturn(false);

        assertThatThrownBy(() -> service.delete(id, false))
                .isInstanceOf(AccountTypeNotFoundException.class)
                .hasMessageContaining("not found");
    }
}