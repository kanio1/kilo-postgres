package io.kilo.bss.accounttype;

import org.mapstruct.Mapper;

import java.util.List;

import static io.kilo.bss.accounttype.AccountTypeDto.AccountTypeRequest;
import static io.kilo.bss.accounttype.AccountTypeDto.AccountTypeResponse;

/**
 * MapStruct mapper dla AccountType - prosty przykład pod testy jednostkowe.
 */
@Mapper(componentModel = "spring")
public interface AccountTypeDtoMapper {

    AccountTypeResponse toResponse(AccountType entity);

    List<AccountTypeResponse> toResponseList(List<AccountType> entities);

    default AccountType toEntity(AccountTypeRequest request) {
        return new AccountType(request.code(), request.description());
    }
}