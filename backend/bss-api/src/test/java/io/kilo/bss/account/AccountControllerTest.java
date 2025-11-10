package io.kilo.bss.account;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.kilo.bss.account.Account.Status;
import jakarta.annotation.Resource;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Map;
import java.util.UUID;

import static org.hamcrest.Matchers.is;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest
@ComponentScan(basePackageClasses = AccountController.class)
@Import(AccountControllerTest.TestSecurityConfig.class)
class AccountControllerTest {

    @Resource
    private MockMvc mockMvc;

    @MockBean
    private AccountService accountService;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    @DisplayName("GET /api/accounts/me should resolve account from JWT subject")
    void meShouldReturnAccountForJwt() throws Exception {
        String externalId = "kc-user-123";
        Account account = buildAccount(UUID.randomUUID(), externalId, "INTERNAL_OPERATOR", Status.ACTIVE, Map.of("k", "v"));

        when(accountService.getByExternalId(externalId)).thenReturn(account);

        mockMvc.perform(get("/api/accounts/me")
                        .with(jwt().jwt(jwt -> jwt.subject(externalId))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.externalId", is(externalId)))
                .andExpect(jsonPath("$.accountTypeCode", is("INTERNAL_OPERATOR")));
    }

    @Test
    @DisplayName("POST /api/accounts should create account for admin")
    void shouldCreateAccountForAdmin() throws Exception {
        UUID id = UUID.randomUUID();
        String externalId = "kc-new";
        String typeCode = "INTERNAL_OPERATOR";

        Account account = buildAccount(id, externalId, typeCode, Status.ACTIVE, Map.of());
        when(accountService.createAccount(eq(externalId), eq(typeCode), anyMap()))
                .thenReturn(account);

        var body = new AccountController.CreateAccountRequest(externalId, typeCode, Map.of());
        mockMvc.perform(post("/api/accounts")
                        .with(jwt().authorities(() -> "ROLE_BSS_ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id", is(id.toString())))
                .andExpect(jsonPath("$.externalId", is(externalId)))
                .andExpect(jsonPath("$.accountTypeCode", is(typeCode)));
    }

    @Test
    @DisplayName("PATCH /api/accounts/{id}/status should change status")
    void shouldChangeStatus() throws Exception {
        UUID id = UUID.randomUUID();
        Account account = buildAccount(id, "ext", "INTERNAL_OPERATOR", Status.SUSPENDED, Map.of());
        when(accountService.changeStatus(eq(id), eq(Status.SUSPENDED))).thenReturn(account);

        var body = new AccountController.ChangeStatusRequest(Status.SUSPENDED);

        mockMvc.perform(patch("/api/accounts/{id}/status", id)
                        .with(jwt().authorities(() -> "ROLE_BSS_ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status", is("SUSPENDED")));
    }

    @Test
    @DisplayName("PATCH /api/accounts/{id}/type should change account type")
    void shouldChangeType() throws Exception {
        UUID id = UUID.randomUUID();
        String newType = "SERVICE_PROVIDER";
        Account account = buildAccount(id, "ext", newType, Status.ACTIVE, Map.of());

        when(accountService.changeAccountType(eq(id), eq(newType))).thenReturn(account);

        var body = new AccountController.ChangeTypeRequest(newType);

        mockMvc.perform(patch("/api/accounts/{id}/type", id)
                        .with(jwt().authorities(() -> "ROLE_BSS_ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accountTypeCode", is(newType)));
    }

    @Test
    @DisplayName("PATCH /api/accounts/{id}/metadata should update metadata")
    void shouldUpdateMetadata() throws Exception {
        UUID id = UUID.randomUUID();
        Map<String, Object> metadata = Map.of("a", 1);
        Account account = buildAccount(id, "ext", "INTERNAL_OPERATOR", Status.ACTIVE, metadata);

        when(accountService.updateMetadata(eq(id), anyMap()))
                .thenReturn(account);

        var body = new AccountController.UpdateMetadataRequest(metadata);

        mockMvc.perform(patch("/api/accounts/{id}/metadata", id)
                        .with(jwt().authorities(() -> "ROLE_BSS_ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.metadata.a", is(1)));
    }

    private Account buildAccount(UUID id,
                                 String externalId,
                                 String typeCode,
                                 Status status,
                                 Map<String, Object> metadata) {
        io.kilo.bss.accounttype.AccountType type = new io.kilo.bss.accounttype.AccountType(typeCode, typeCode);
        Account account = new Account(externalId, type, metadata);
        try {
            var idField = Account.class.getDeclaredField("id");
            idField.setAccessible(true);
            idField.set(account, id);
            var statusField = Account.class.getDeclaredField("status");
            statusField.setAccessible(true);
            statusField.set(account, status);
        } catch (Exception ignored) {
        }
        return account;
    }

    @Configuration
    @EnableWebSecurity
    static class TestSecurityConfig {
        
        @org.springframework.context.annotation.Bean
        SecurityFilterChain testSecurityFilterChain(HttpSecurity http) throws Exception {
            http
                .csrf(csrf -> csrf.disable())
                .authorizeHttpRequests(registry -> registry
                    .requestMatchers("/**").permitAll()
                    .anyRequest().denyAll()
                )
                .oauth2ResourceServer(oauth2 -> oauth2.jwt());
            return http.build();
        }
    }
}