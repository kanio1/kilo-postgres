package io.kilo.bss.accounttype;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import javax.annotation.processing.Generated;
import org.springframework.stereotype.Component;

@Generated(
    value = "org.mapstruct.ap.MappingProcessor",
    date = "2025-11-10T20:46:36+0000",
    comments = "version: 1.5.5.Final, compiler: javac, environment: Java 21.0.9-ea (Ubuntu)"
)
@Component
public class AccountTypeDtoMapperImpl implements AccountTypeDtoMapper {

    @Override
    public AccountTypeDto.AccountTypeResponse toResponse(AccountType entity) {
        if ( entity == null ) {
            return null;
        }

        UUID id = null;
        String code = null;
        String description = null;

        id = entity.getId();
        code = entity.getCode();
        description = entity.getDescription();

        AccountTypeDto.AccountTypeResponse accountTypeResponse = new AccountTypeDto.AccountTypeResponse( id, code, description );

        return accountTypeResponse;
    }

    @Override
    public List<AccountTypeDto.AccountTypeResponse> toResponseList(List<AccountType> entities) {
        if ( entities == null ) {
            return null;
        }

        List<AccountTypeDto.AccountTypeResponse> list = new ArrayList<AccountTypeDto.AccountTypeResponse>( entities.size() );
        for ( AccountType accountType : entities ) {
            list.add( toResponse( accountType ) );
        }

        return list;
    }
}
