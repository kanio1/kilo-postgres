package io.kilo.bss.accounttype;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface AccountTypeRepository extends JpaRepository<AccountType, UUID> {

    boolean existsByCode(String code);

    Optional<AccountType> findByCode(String code);
}