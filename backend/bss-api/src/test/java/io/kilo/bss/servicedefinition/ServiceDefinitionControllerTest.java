package io.kilo.bss.servicedefinition;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.kilo.bss.servicedefinition.ServiceDefinition.Type;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import jakarta.annotation.Resource;
import java.util.List;
import java.util.UUID;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * WebMvcTest for ServiceDefinitionController.
 * Uses a minimal security config to allow jwt() principal.
 */
@WebMvcTest(controllers = ServiceDefinitionController.class)
@Import(ServiceDefinitionControllerTest.TestSecurityConfig.class)
class ServiceDefinitionControllerTest {

    @Resource
    private MockMvc mockMvc;

    @MockBean
    private ServiceDefinitionService service;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    @DisplayName("POST /api/service-definitions creates definition for BSS_ADMIN")
    void create_asAdmin() throws Exception {
        UUID id = UUID.randomUUID();
        String code = "INTERNET_100";
        var def = new ServiceDefinition(code, Type.INTERNET, "{}");
        setId(def, id);

        when(service.create(eq(code), eq(Type.INTERNET), eq("{}"))).thenReturn(def);

        var req = new ServiceDefinitionController.CreateServiceDefinitionRequest(code, Type.INTERNET, "{}");

        mockMvc.perform(post("/api/service-definitions")
                        .with(jwt().authorities(() -> "ROLE_BSS_ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id", is(id.toString())))
                .andExpect(jsonPath("$.code", is(code)))
                .andExpect(jsonPath("$.type", is("INTERNET")));
    }

    @Test
    @DisplayName("GET /api/service-definitions returns list")
    void list_definitions() throws Exception {
        var d1 = new ServiceDefinition("S1", Type.IPTV, "{}");
        var d2 = new ServiceDefinition("S2", Type.INTERNET, "{}");
        setId(d1, UUID.randomUUID());
        setId(d2, UUID.randomUUID());

        when(service.getAll()).thenReturn(List.of(d1, d2));

        mockMvc.perform(get("/api/service-definitions")
                        .with(jwt().authorities(() -> "ROLE_BSS_OPERATOR")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)));
    }

    private void setId(ServiceDefinition def, UUID id) {
        try {
            var f = ServiceDefinition.class.getDeclaredField("id");
            f.setAccessible(true);
            f.set(def, id);
        } catch (Exception ignored) {
        }
    }

    // Minimal security config for WebMvcTest:
    // - /api/service-definitions/** must be authenticated
    // - roles evaluated via @PreAuthorize on controller (RESOURCE/BSS roles)
    // - other requests denied
    @org.springframework.context.annotation.Configuration
    @org.springframework.security.config.annotation.web.configuration.EnableWebSecurity
    @org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity
    static class TestSecurityConfig {

        @org.springframework.context.annotation.Bean
        org.springframework.security.web.SecurityFilterChain testSecurityFilterChain(
                org.springframework.security.config.annotation.web.builders.HttpSecurity http
        ) throws Exception {
            http
                    .csrf(csrf -> csrf.disable())
                    .authorizeHttpRequests(registry -> registry
                            .requestMatchers("/api/service-definitions/**").authenticated()
                            .anyRequest().denyAll()
                    )
                    .oauth2ResourceServer(oauth2 -> oauth2.jwt());
            return http.build();
        }

        /**
         * Dummy JwtDecoder bean required by oauth2ResourceServer().jwt().
         * For WebMvcTest we don't validate signatures, only need the bean.
         */
        @org.springframework.context.annotation.Bean
        org.springframework.security.oauth2.jwt.JwtDecoder jwtDecoder() {
            return token -> null;
        }
    }
}