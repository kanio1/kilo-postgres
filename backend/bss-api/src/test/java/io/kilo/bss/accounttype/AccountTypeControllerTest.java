package io.kilo.bss.accounttype;

import io.kilo.bss.accounttype.exception.AccountTypeExceptions.AccountTypeInUseException;
import io.kilo.bss.accounttype.exception.AccountTypeExceptions.AccountTypeNotFoundException;
import io.kilo.bss.accounttype.exception.AccountTypeExceptions.DuplicateAccountTypeCodeException;
import jakarta.annotation.Resource;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.UUID;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(AccountTypeController.class)
class AccountTypeControllerTest {

    @Resource
    private MockMvc mockMvc;

    @MockBean
    private AccountTypeService service;

    @Test
    @DisplayName("GET /api/account-types wymaga roli BSS_ADMIN")
    void getAll_requiresAdminRole() throws Exception {
        mockMvc.perform(get("/api/account-types"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("GET /api/account-types zwraca listę typów kont")
    void getAll_returnsListForAdmin() throws Exception {
        var at1 = new AccountType("ADMIN", "Admin");
        var at2 = new AccountType("OP", "Operator");
        when(service.getAll()).thenReturn(List.of(at1, at2));

        mockMvc.perform(get("/api/account-types")
                        .with(jwt().authorities(() -> "ROLE_BSS_ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].code").value("ADMIN"))
                .andExpect(jsonPath("$[1].code").value("OP"));
    }

    @Test
    @DisplayName("POST /api/account-types tworzy nowy typ konta")
    void create_createsAccountType() throws Exception {
        var created = new AccountType("ADMIN", "Admin");
        when(service.create(eq("ADMIN"), eq("Admin"))).thenReturn(created);

        mockMvc.perform(post("/api/account-types")
                        .with(jwt().authorities(() -> "ROLE_BSS_ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "code": "ADMIN",
                                  "description": "Admin"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", containsString("/api/account-types/")))
                .andExpect(jsonPath("$.code").value("ADMIN"))
                .andExpect(jsonPath("$.description").value("Admin"));
    }

    @Test
    @DisplayName("POST /api/account-types zwraca 409 dla duplikatu code")
    void create_duplicateCode_returnsConflict() throws Exception {
        when(service.create(anyString(), anyString()))
                .thenThrow(new DuplicateAccountTypeCodeException("already exists"));

        mockMvc.perform(post("/api/account-types")
                        .with(jwt().authorities(() -> "ROLE_BSS_ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "code": "ADMIN",
                                  "description": "Admin"
                                }
                                """))
                .andExpect(status().isConflict())
                .andExpect(content().string(containsString("already exists")));
    }

    @Test
    @DisplayName("GET /api/account-types/{id} zwraca 404 gdy nie znaleziono")
    void getById_notFound_returns404() throws Exception {
        UUID id = UUID.randomUUID();
        when(service.getById(eq(id))).thenThrow(new AccountTypeNotFoundException("not found"));

        mockMvc.perform(get("/api/account-types/{id}", id)
                        .with(jwt().authorities(() -> "ROLE_BSS_ADMIN")))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("DELETE /api/account-types/{id}?inUse=true zwraca 400 gdy w użyciu")
    void delete_inUse_returnsBadRequest() throws Exception {
        UUID id = UUID.randomUUID();
        org.mockito.Mockito.doThrow(new AccountTypeInUseException("in use"))
                .when(service).delete(eq(id), eq(true));

        mockMvc.perform(delete("/api/account-types/{id}", id)
                        .with(jwt().authorities(() -> "ROLE_BSS_ADMIN"))
                        .param("inUse", "true"))
                .andExpect(status().isBadRequest());
    }

    @Configuration
    @EnableWebSecurity
    @EnableMethodSecurity
    static class TestSecurityConfig {

        @Bean
        org.springframework.security.web.SecurityFilterChain testSecurityFilterChain(
                org.springframework.security.config.annotation.web.builders.HttpSecurity http
        ) throws Exception {
            http
                .csrf(csrf -> csrf.disable())
                .authorizeHttpRequests(registry -> registry
                    .requestMatchers("/api/account-types/**").authenticated()
                    .anyRequest().denyAll()
                )
                .oauth2ResourceServer(oauth2 -> oauth2.jwt());
            return http.build();
        }

        @Bean
        JwtDecoder jwtDecoder() {
            return token -> org.springframework.security.oauth2.jwt.Jwt.withTokenValue(token)
                    .header("alg", "none")
                    .claim("sub", "test-subject")
                    .build();
        }
    }
}