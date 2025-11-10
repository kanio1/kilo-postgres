package io.kilo.bss.servicedefinition;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

/**
 * REST API dla ServiceDefinition.
 */
@RestController
@RequestMapping("/api/service-definitions")
@RequiredArgsConstructor
@Validated
public class ServiceDefinitionController {

    private final ServiceDefinitionService service;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('BSS_ADMIN')")
    public ServiceDefinitionResponse create(@Valid @RequestBody CreateServiceDefinitionRequest request) {
        ServiceDefinition def = service.create(
                request.code(),
                request.type(),
                request.paramsJson()
        );
        return ServiceDefinitionResponse.from(def);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('BSS_ADMIN','BSS_OPERATOR','SERVICE_PROVIDER','NETWORK_OPERATOR')")
    public ServiceDefinitionResponse getById(@PathVariable UUID id) {
        return ServiceDefinitionResponse.from(service.getById(id));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('BSS_ADMIN','BSS_OPERATOR','SERVICE_PROVIDER','NETWORK_OPERATOR')")
    public List<ServiceDefinitionResponse> list() {
        return service.getAll()
                .stream()
                .map(ServiceDefinitionResponse::from)
                .toList();
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('BSS_ADMIN')")
    public ServiceDefinitionResponse update(@PathVariable UUID id,
                                            @Valid @RequestBody UpdateServiceDefinitionRequest request) {
        ServiceDefinition def = service.update(
                id,
                request.type(),
                request.paramsJson()
        );
        return ServiceDefinitionResponse.from(def);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('BSS_ADMIN')")
    public void delete(@PathVariable UUID id) {
        service.delete(id);
    }

    // DTOs

    public record CreateServiceDefinitionRequest(
            @NotBlank String code,
            @NotNull ServiceDefinition.Type type,
            String paramsJson
    ) {
    }

    public record UpdateServiceDefinitionRequest(
            ServiceDefinition.Type type,
            String paramsJson
    ) {
    }

    public record ServiceDefinitionResponse(
            UUID id,
            String code,
            ServiceDefinition.Type type,
            String paramsJson
    ) {
        public static ServiceDefinitionResponse from(ServiceDefinition def) {
            return new ServiceDefinitionResponse(
                    def.getId(),
                    def.getCode(),
                    def.getType(),
                    def.getParamsJson()
            );
        }
    }
}