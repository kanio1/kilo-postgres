package io.kilo.bss.product;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

/**
 * REST API dla Product:
 * - tworzenie produktu jako kompozycji ServiceDefinition
 * - min. 1 service wymagany (walidacja w ProductService/Product)
 */
@RestController
@RequestMapping("/api/products")
@RequiredArgsConstructor
@Validated
public class ProductController {

    private final ProductService productService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('BSS_ADMIN')")
    public ProductResponse create(@Valid @RequestBody CreateProductRequest request) {
        var product = productService.create(
                request.code(),
                request.name(),
                request.serviceDefinitionIds()
        );
        return ProductResponse.from(product);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('BSS_ADMIN','BSS_OPERATOR','SERVICE_PROVIDER','NETWORK_OPERATOR')")
    public ProductResponse getById(@PathVariable UUID id) {
        return ProductResponse.from(productService.getById(id));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('BSS_ADMIN','BSS_OPERATOR','SERVICE_PROVIDER','NETWORK_OPERATOR')")
    public List<ProductResponse> list() {
        return productService.getAll()
                .stream()
                .map(ProductResponse::from)
                .toList();
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('BSS_ADMIN')")
    public ProductResponse update(@PathVariable UUID id,
                                  @Valid @RequestBody UpdateProductRequest request) {
        var product = productService.update(
                id,
                request.name(),
                request.serviceDefinitionIds()
        );
        return ProductResponse.from(product);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('BSS_ADMIN')")
    public void delete(@PathVariable UUID id) {
        productService.delete(id);
    }

    // DTOs

    public record CreateProductRequest(
            @NotBlank String code,
            @NotBlank String name,
            @NotEmpty List<UUID> serviceDefinitionIds
    ) {
    }

    public record UpdateProductRequest(
            String name,
            List<UUID> serviceDefinitionIds
    ) {
    }

    public record ProductResponse(
            UUID id,
            String code,
            String name,
            List<UUID> serviceDefinitionIds
    ) {
        public static ProductResponse from(Product product) {
            var ids = product.getServices()
                    .stream()
                    .map(s -> s.getId())
                    .toList();
            return new ProductResponse(
                    product.getId(),
                    product.getCode(),
                    product.getName(),
                    ids
            );
        }
    }
}