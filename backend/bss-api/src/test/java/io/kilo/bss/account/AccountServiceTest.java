package io.kilo.bss.account;

import io.kilo.bss.account.Account.Status;
import io.kilo.bss.accounttype.AccountType;
import io.kilo.bss.accounttype.AccountTypeRepository;
import io.kilo.bss.accounttype.exception.AccountTypeExceptions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentMatchers;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static io.kilo.bss.account.AccountExceptions.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

/**
 * Unit tests for AccountService focusing on domain rules:
 * - createAccount with existing/non-existing AccountType
 * - unique externalId
 * - status transitions
 * - changeAccountType
 * - updateMetadata
 */
class AccountServiceTest {

    private final AccountRepository accountRepository = mock(AccountRepository.class);
    private final AccountTypeRepository accountTypeRepository = mock(AccountTypeRepository.class);
    private final AccountService service = new AccountService(accountRepository, accountTypeRepository);

    @Nested
    class GetByExternalId {

        @Test
        @DisplayName("should return account when found by externalId")
        void shouldReturnAccountByExternalId() {
            String externalId = "kc-user-1";
            Account account = mock(Account.class);
            when(accountRepository.findByExternalId(externalId)).thenReturn(Optional.of(account));

            Account result = service.getByExternalId(externalId);

            assertThat(result).isSameAs(account);
        }

        @Test
        @DisplayName("should throw when account not found by externalId")
        void shouldThrowWhenNotFoundByExternalId() {
            String externalId = "missing";
            when(accountRepository.findByExternalId(externalId)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.getByExternalId(externalId))
                    .isInstanceOf(AccountNotFoundByExternalIdException.class)
                    .hasMessageContaining(externalId);
        }
    }

    @Nested
    class CreateAccountTests {

        @Test
        @DisplayName("should create account when externalId unique and accountType exists")
        void shouldCreateAccount() {
            String externalId = "kc-user-2";
            String typeCode = "INTERNAL_OPERATOR";
            Map<String, Object> metadata = Map.of("key", "value");

            when(accountRepository.findByExternalId(externalId)).thenReturn(Optional.empty());
            AccountType type = new AccountType(typeCode, "desc");
            when(accountTypeRepository.findByCode(typeCode)).thenReturn(Optional.of(type));
            when(accountRepository.save(ArgumentMatchers.any(Account.class)))
                    .thenAnswer(invocation -> invocation.getArgument(0));

            Account result = service.createAccount(externalId, typeCode, metadata);

            assertThat(result.getExternalId()).isEqualTo(externalId);
            assertThat(result.getAccountType()).isEqualTo(type);
            assertThat(result.getStatus()).isEqualTo(Status.ACTIVE);
            assertThat(result.getMetadata()).containsEntry("key", "value");
            verify(accountRepository).save(result);
        }

        @Test
        @DisplayName("should fail when externalId already exists")
        void shouldFailOnDuplicateExternalId() {
            String externalId = "kc-user-3";
            when(accountRepository.findByExternalId(externalId))
                    .thenReturn(Optional.of(mock(Account.class)));

            assertThatThrownBy(() -> service.createAccount(externalId, "ANY", Map.of()))
                    .isInstanceOf(DuplicateExternalIdException.class);
        }

        @Test
        @DisplayName("should fail when accountType not found")
        void shouldFailWhenAccountTypeMissing() {
            String externalId = "kc-user-4";
            String typeCode = "UNKNOWN";
            when(accountRepository.findByExternalId(externalId)).thenReturn(Optional.empty());
            when(accountTypeRepository.findByCode(typeCode)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.createAccount(externalId, typeCode, Map.of()))
                    .isInstanceOf(AccountTypeExceptions.AccountTypeNotFoundException.class);
        }
    }

    @Nested
    class StatusAndTypeChanges {

        @Test
        @DisplayName("should change status to SUSPENDED and ACTIVE")
        void shouldChangeStatus() {
            UUID id = UUID.randomUUID();
            Account account = new Account("ext", new AccountType("CODE", "desc"), Map.of());
            when(accountRepository.findById(id)).thenReturn(Optional.of(account));

            service.changeStatus(id, Status.SUSPENDED);
            assertThat(account.getStatus()).isEqualTo(Status.SUSPENDED);

            service.changeStatus(id, Status.ACTIVE);
            assertThat(account.getStatus()).isEqualTo(Status.ACTIVE);
        }

        @Test
        @DisplayName("should change account type")
        void shouldChangeAccountType() {
            UUID id = UUID.randomUUID();
            AccountType oldType = new AccountType("OLD", "old");
            Account account = new Account("ext", oldType, Map.of());
            when(accountRepository.findById(id)).thenReturn(Optional.of(account));

            AccountType newType = new AccountType("NEW", "new");
            when(accountTypeRepository.findByCode("NEW")).thenReturn(Optional.of(newType));

            service.changeAccountType(id, "NEW");

            assertThat(account.getAccountType()).isEqualTo(newType);
        }

        @Test
        @DisplayName("should update metadata")
        void shouldUpdateMetadata() {
            UUID id = UUID.randomUUID();
            Account account = new Account("ext", new AccountType("CODE", "desc"), Map.of());
            when(accountRepository.findById(id)).thenReturn(Optional.of(account));

            Map<String, Object> newMetadata = Map.of("a", 1, "b", "two");

            service.updateMetadata(id, newMetadata);

            assertThat(account.getMetadata()).isEqualTo(newMetadata);
        }

        @Test
        @DisplayName("should throw when account not found by id")
        void shouldThrowWhenAccountNotFoundById() {
            UUID id = UUID.randomUUID();
            when(accountRepository.findById(id)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.getById(id))
                    .isInstanceOf(AccountNotFoundException.class);
        }
    }
}