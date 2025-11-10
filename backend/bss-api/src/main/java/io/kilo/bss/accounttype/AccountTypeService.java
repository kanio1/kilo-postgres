package io.kilo.bss.accounttype;

import io.kilo.bss.accounttype.exception.AccountTypeExceptions.AccountTypeInUseException;
import io.kilo.bss.accounttype.exception.AccountTypeExceptions.AccountTypeNotFoundException;
import io.kilo.bss.accounttype.exception.AccountTypeExceptions.DuplicateAccountTypeCodeException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@Transactional
public class AccountTypeService {

    private final AccountTypeRepository repository;

    public AccountTypeService(AccountTypeRepository repository) {
        this.repository = repository;
    }

    public List<AccountType> getAll() {
        return repository.findAll();
    }

    public AccountType getById(UUID id) {
        return repository.findById(id)
                .orElseThrow(() -> new AccountTypeNotFoundException("AccountType with id=" + id + " not found"));
    }

    public AccountType create(String code, String description) {
        if (repository.existsByCode(code)) {
            throw new DuplicateAccountTypeCodeException("AccountType with code=" + code + " already exists");
        }
        AccountType entity = new AccountType(code, description);
        return repository.save(entity);
    }

    public AccountType update(UUID id, String description) {
        AccountType existing = getById(id);
        existing.update(description);
        return repository.save(existing);
    }

    public void delete(UUID id, boolean inUse) {
        // W SPRINT 1 symulujemy walidację "in use" parametrem (później powiążemy z Account)
        if (inUse) {
            throw new AccountTypeInUseException("AccountType with id=" + id + " is in use and cannot be deleted");
        }
        if (!repository.existsById(id)) {
            throw new AccountTypeNotFoundException("AccountType with id=" + id + " not found");
        }
        repository.deleteById(id);
    }
}