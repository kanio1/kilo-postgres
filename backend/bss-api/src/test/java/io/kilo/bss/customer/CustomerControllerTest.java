package io.kilo.bss.customer;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.kilo.bss.customer.Customer.Type;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.test.web.servlet.MockMvc;

import jakarta.annotation.Resource;
import java.util.UUID;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * WebMvcTest for CustomerController according to SPRINT 1:
 * - all /api/customers/** endpoints require authentication
 * - authorization based on roles configured via @PreAuthorize in controller
 * - local minimal SecurityFilterChain instead of global SecurityConfig
 * - CustomerService is mocked
 */
@WebMvcTest(controllers = CustomerController.class)
@Import(CustomerControllerTest.TestSecurityConfig.class)
class CustomerControllerTest {

    @Resource
    private MockMvc mockMvc;

    @MockBean
    private CustomerService customerService;

    /**
     * Dummy JwtDecoder bean required when oauth2ResourceServer().jwt() is configured
     * in TestSecurityConfig. For WebMvcTest we don't validate JWT, only need wiring.
     */
    @MockBean
    private JwtDecoder jwtDecoder;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    @DisplayName("POST /api/customers requires auth")
    void create_requiresAuth() throws Exception {
        var request = new CustomerController.CreateCustomerRequest(
                Type.INDIVIDUAL,
                "John Doe",
                null,
                null
        );

        mockMvc.perform(post("/api/customers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("POST /api/customers as BSS_ADMIN creates customer")
    void create_asAdmin() throws Exception {
        UUID id = UUID.randomUUID();
        var created = buildCustomer(id, Type.INDIVIDUAL, "John Doe");

        when(customerService.create(any(CustomerService.CreateCustomerCommand.class)))
                .thenReturn(created);

        var request = new CustomerController.CreateCustomerRequest(
                Type.INDIVIDUAL,
                "John Doe",
                null,
                null
        );

        mockMvc.perform(post("/api/customers")
                        .with(jwt().authorities(() -> "ROLE_BSS_ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id", is(id.toString())))
                .andExpect(jsonPath("$.type", is("INDIVIDUAL")))
                .andExpect(jsonPath("$.name", is("John Doe")));
    }

    @Test
    @DisplayName("GET /api/customers/{id} requires auth")
    void getById_requiresAuth() throws Exception {
        mockMvc.perform(get("/api/customers/{id}", UUID.randomUUID()))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("GET /api/customers/{id} with allowed role returns customer")
    void getById_withRole() throws Exception {
        UUID id = UUID.randomUUID();
        var customer = buildCustomer(id, Type.BUSINESS, "ACME");

        when(customerService.getById(eq(id))).thenReturn(customer);

        mockMvc.perform(get("/api/customers/{id}", id)
                        .with(jwt().authorities(
                                () -> "ROLE_BSS_OPERATOR" // allowed by @PreAuthorize
                        )))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id", is(id.toString())))
                .andExpect(jsonPath("$.name", is("ACME")))
                .andExpect(jsonPath("$.type", is("BUSINESS")));
    }

    @Test
    @DisplayName("GET /api/customers as BSS_ADMIN returns list")
    void list_asAdmin() throws Exception {
        var c1 = buildCustomer(UUID.randomUUID(), Type.INDIVIDUAL, "John");
        var c2 = buildCustomer(UUID.randomUUID(), Type.BUSINESS, "ACME");

        when(customerService.getAll()).thenReturn(java.util.List.of(c1, c2));

        mockMvc.perform(get("/api/customers")
                        .with(jwt().authorities(() -> "ROLE_BSS_ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)));
    }

    @Test
    @DisplayName("PUT /api/customers/{id} as BSS_OPERATOR updates customer")
    void update_asOperator() throws Exception {
        UUID id = UUID.randomUUID();
        var updated = buildCustomer(id, Type.INDIVIDUAL, "New Name");

        when(customerService.update(eq(id), any(CustomerService.UpdateCustomerCommand.class)))
                .thenReturn(updated);

        var request = new CustomerController.UpdateCustomerRequest(
                "New Name",
                null,
                null
        );

        mockMvc.perform(put("/api/customers/{id}", id)
                        .with(jwt().authorities(() -> "ROLE_BSS_OPERATOR"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id", is(id.toString())))
                .andExpect(jsonPath("$.name", is("New Name")));
    }

    @Test
    @DisplayName("DELETE /api/customers/{id} as BSS_ADMIN deletes customer")
    void delete_asAdmin() throws Exception {
        UUID id = UUID.randomUUID();

        mockMvc.perform(delete("/api/customers/{id}", id)
                        .with(jwt().authorities(() -> "ROLE_BSS_ADMIN")))
                .andExpect(status().isNoContent());
    }

    @Test
    @DisplayName("DELETE /api/customers/{id} without proper role is forbidden")
    void delete_withoutAdminRole_forbidden() throws Exception {
        UUID id = UUID.randomUUID();

        mockMvc.perform(delete("/api/customers/{id}", id)
                        .with(jwt().authorities(() -> "ROLE_BSS_OPERATOR")))
                .andExpect(status().isForbidden());
    }

    // --- Helpers

    private Customer buildCustomer(UUID id, Type type, String name) {
        Customer c = new Customer(type, name);
        try {
            var idField = Customer.class.getDeclaredField("id");
            idField.setAccessible(true);
            idField.set(c, id);
        } catch (Exception ignored) {
        }
        return c;
    }

    // --- Minimal security configuration for this WebMvcTest
    // Aligns with SPRINT 1 requirements:
    // - /api/customers/** must be authenticated
    // - roles are evaluated via @PreAuthorize on controller methods
    // - other requests are denied
    @Configuration
    @EnableWebSecurity
    @EnableMethodSecurity
    static class TestSecurityConfig {
 
        @Bean
        SecurityFilterChain testSecurityFilterChain(org.springframework.security.config.annotation.web.builders.HttpSecurity http)
                throws Exception {
            http
                    .csrf(csrf -> csrf.disable())
                    .authorizeHttpRequests(registry -> registry
                            .requestMatchers("/api/customers/**").authenticated()
                            .anyRequest().denyAll()
                    )
                    .oauth2ResourceServer(oauth2 -> oauth2.jwt());
            return http.build();
        }

        /**
         * Dummy JwtDecoder bean required by oauth2ResourceServer().jwt().
         * For WebMvcTest we don't validate JWT signatures.
         */
        @Bean
        JwtDecoder jwtDecoder() {
            return token -> org.springframework.security.oauth2.jwt.Jwt.withTokenValue(token)
                    .header("alg", "none")
                    .claim("sub", "test-subject")
                    .build();
        }
    }
}