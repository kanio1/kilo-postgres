package io.kilo.bss.coverage;

import io.kilo.bss.customer.CustomerService;
import io.kilo.bss.customeraddress.Address;
import io.kilo.bss.customeraddress.AddressRepository;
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
 * CoverageNode REST API - realizuje zakres S3.2 (Coverage Nodes) ze sprint-1:
 * - CRUD CoverageNode
 * - powiązania z Address
 * - walidacja coverage klienta (proxy do CoverageNodeService.isCustomerCovered)
 */
@RestController
@RequestMapping("/api/coverage-nodes")
@Validated
@RequiredArgsConstructor
public class CoverageNodeController {

    private final CoverageNodeService coverageNodeService;
    private final AddressRepository addressRepository;
    private final CustomerService customerService;

    // --- CRUD ---

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('BSS_ADMIN')")
    public CoverageNodeResponse create(@Valid @RequestBody CreateCoverageNodeRequest request) {
        CoverageNode node = coverageNodeService.create(
                request.name(),
                request.type(),
                request.geoArea()
        );
        return CoverageNodeResponse.from(node);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('BSS_ADMIN','BSS_OPERATOR','NETWORK_OPERATOR')")
    public CoverageNodeResponse getById(@PathVariable UUID id) {
        return CoverageNodeResponse.from(coverageNodeService.getById(id));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('BSS_ADMIN','BSS_OPERATOR','NETWORK_OPERATOR')")
    public List<CoverageNodeResponse> list() {
        // W Sprint 1: prosty listing wszystkich CoverageNode
        return coverageNodeService.searchByName(null).stream()
                .map(CoverageNodeResponse::from)
                .toList();
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('BSS_ADMIN')")
    public CoverageNodeResponse update(@PathVariable UUID id,
                                       @Valid @RequestBody UpdateCoverageNodeRequest request) {
        CoverageNode node = coverageNodeService.update(
                id,
                request.name(),
                request.type(),
                request.geoArea()
        );
        return CoverageNodeResponse.from(node);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('BSS_ADMIN')")
    public void delete(@PathVariable UUID id) {
        coverageNodeService.delete(id);
    }

    // --- Address binding ---

    @PostMapping("/{id}/addresses/{addressId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('BSS_ADMIN')")
    public void addAddress(@PathVariable UUID id, @PathVariable UUID addressId) {
        coverageNodeService.addAddress(id, addressId);
    }

    // --- Coverage check ---

    @GetMapping("/{id}/coverage/check")
    @PreAuthorize("hasAnyRole('BSS_ADMIN','BSS_OPERATOR','SERVICE_PROVIDER','NETWORK_OPERATOR')")
    public CoverageCheckResponse checkCoverage(@PathVariable UUID id,
                                               @RequestParam("customerId") UUID customerId) {
        // Walidujemy, że klient istnieje (service rzuci wyjątek jeśli nie)
        customerService.getById(customerId);
        boolean covered = coverageNodeService.isCustomerCovered(id, customerId);
        return new CoverageCheckResponse(id, customerId, covered);
    }

    // --- DTOs ---

    public record CreateCoverageNodeRequest(
            @NotBlank String name,
            @NotNull CoverageNode.Type type,
            String geoArea
    ) {
    }

    public record UpdateCoverageNodeRequest(
            @NotBlank String name,
            @NotNull CoverageNode.Type type,
            String geoArea
    ) {
    }

    public record CoverageNodeResponse(
            UUID id,
            String name,
            CoverageNode.Type type,
            String geoArea
    ) {
        public static CoverageNodeResponse from(CoverageNode node) {
            return new CoverageNodeResponse(
                    node.getId(),
                    node.getName(),
                    node.getType(),
                    node.getGeoArea()
            );
        }
    }

    public record CoverageCheckResponse(
            UUID coverageNodeId,
            UUID customerId,
            boolean covered
    ) {
    }
}