package io.kilo.bss.account;

import io.kilo.bss.accounttype.AccountType;
import io.kilo.bss.accounttype.AccountTypeRepository;
import io.kilo.bss.accounttype.exception.AccountTypeExceptions;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional
public class AccountService {

    private final AccountRepository accountRepository;
    private final AccountTypeRepository accountTypeRepository;

    public Account getOrCreateForExternalUser(String externalId, String accountTypeCode, Map<String, Object> metadata) {
        return accountRepository.findByExternalId(externalId)
                .orElseGet(() -> createAccount(externalId, accountTypeCode, metadata));
    }

    public Account getByExternalId(String externalId) {
        return accountRepository.findByExternalId(externalId)
                .orElseThrow(() -> new AccountExceptions.AccountNotFoundByExternalIdException(externalId));
    }

    public Account createAccount(String externalId, String accountTypeCode, Map<String, Object> metadata) {
        if (accountRepository.findByExternalId(externalId).isPresent()) {
            throw new AccountExceptions.DuplicateExternalIdException(externalId);
        }

        AccountType type = accountTypeRepository.findByCode(accountTypeCode)
                .orElseThrow(() -> new AccountTypeExceptions.AccountTypeNotFoundException("code=" + accountTypeCode));

        Account account = new Account(externalId, type, metadata);
        return accountRepository.save(account);
    }

    public Account changeStatus(UUID id, Account.Status newStatus) {
        Account account = getById(id);
        switch (newStatus) {
            case ACTIVE -> account.activate();
            case SUSPENDED -> account.suspend();
            default -> throw new IllegalArgumentException("Unsupported status: " + newStatus);
        }
        return account;
    }

    public Account changeAccountType(UUID id, String newAccountTypeCode) {
        Account account = getById(id);
        AccountType newType = accountTypeRepository.findByCode(newAccountTypeCode)
                .orElseThrow(() -> new AccountTypeExceptions.AccountTypeNotFoundException("code=" + newAccountTypeCode));
        account.changeAccountType(newType);
        return account;
    }

    public Account updateMetadata(UUID id, Map<String, Object> metadata) {
        Account account = getById(id);
        account.updateMetadata(metadata);
        return account;
    }

    public Account getById(UUID id) {
        return accountRepository.findById(id)
                .orElseThrow(() -> new AccountExceptions.AccountNotFoundException(id));
    }
}