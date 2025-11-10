package io.kilo.bss.pricing;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * REST API dla PriceList i PriceListItem.
 * Uproszczony model na potrzeby Sprint 1 jako baza pod Subscription.
 */
@RestController
@RequestMapping("/api/price-lists")
@RequiredArgsConstructor
@Validated
public class PriceListController {

    private final PriceListService priceListService;

    // --- PriceList CRUD ---

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('BSS_ADMIN')")
    public PriceListResponse create(@Valid @RequestBody CreatePriceListRequest request) {
        var pl = priceListService.create(
                request.name(),
                request.validFrom(),
                request.validTo()
        );
        return PriceListResponse.from(pl);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('BSS_ADMIN','BSS_OPERATOR','SERVICE_PROVIDER','NETWORK_OPERATOR')")
    public PriceListResponse getById(@PathVariable UUID id) {
        return PriceListResponse.from(priceListService.getById(id));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('BSS_ADMIN','BSS_OPERATOR','SERVICE_PROVIDER','NETWORK_OPERATOR')")
    public List<PriceListResponse> list() {
        return priceListService.getAll()
                .stream()
                .map(PriceListResponse::from)
                .toList();
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('BSS_ADMIN')")
    public PriceListResponse update(@PathVariable UUID id,
                                    @Valid @RequestBody UpdatePriceListRequest request) {
        var pl = priceListService.update(
                id,
                request.name(),
                request.validFrom(),
                request.validTo()
        );
        return PriceListResponse.from(pl);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('BSS_ADMIN')")
    public void delete(@PathVariable UUID id) {
        priceListService.delete(id);
    }

    // --- PriceListItem operations ---

    @PostMapping("/{id}/items/product")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('BSS_ADMIN')")
    public PriceListItemResponse addProductItem(@PathVariable UUID id,
                                                @Valid @RequestBody AddProductItemRequest request) {
        var item = priceListService.addProductItem(
                id,
                request.productId(),
                request.price(),
                request.currency()
        );
        return PriceListItemResponse.from(item);
    }

    @PostMapping("/{id}/items/service")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('BSS_ADMIN')")
    public PriceListItemResponse addServiceItem(@PathVariable UUID id,
                                                @Valid @RequestBody AddServiceItemRequest request) {
        var item = priceListService.addServiceItem(
                id,
                request.serviceDefinitionId(),
                request.price(),
                request.currency()
        );
        return PriceListItemResponse.from(item);
    }

    @DeleteMapping("/{priceListId}/items/{itemId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('BSS_ADMIN')")
    public void removeItem(@PathVariable UUID priceListId,
                           @PathVariable UUID itemId) {
        priceListService.removeItem(priceListId, itemId);
    }

    // --- DTOs ---

    public record CreatePriceListRequest(
            @NotBlank String name,
            @NotNull LocalDate validFrom,
            LocalDate validTo
    ) {
    }

    public record UpdatePriceListRequest(
            String name,
            LocalDate validFrom,
            LocalDate validTo
    ) {
    }

    public record AddProductItemRequest(
            @NotNull UUID productId,
            @NotNull @PositiveOrZero BigDecimal price,
            @NotBlank String currency
    ) {
    }

    public record AddServiceItemRequest(
            @NotNull UUID serviceDefinitionId,
            @NotNull @PositiveOrZero BigDecimal price,
            @NotBlank String currency
    ) {
    }

    public record PriceListResponse(
            UUID id,
            String name,
            LocalDate validFrom,
            LocalDate validTo
    ) {
        public static PriceListResponse from(PriceList pl) {
            return new PriceListResponse(
                    pl.getId(),
                    pl.getName(),
                    pl.getValidFrom(),
                    pl.getValidTo()
            );
        }
    }

    public record PriceListItemResponse(
            UUID id,
            UUID productId,
            UUID serviceDefinitionId,
            BigDecimal price,
            String currency
    ) {
        public static PriceListItemResponse from(PriceListItem item) {
            UUID productId = item.getProduct() != null ? item.getProduct().getId() : null;
            UUID serviceId = item.getServiceDefinition() != null ? item.getServiceDefinition().getId() : null;
            return new PriceListItemResponse(
                    item.getId(),
                    productId,
                    serviceId,
                    item.getPrice(),
                    item.getCurrency()
            );
        }
    }
}