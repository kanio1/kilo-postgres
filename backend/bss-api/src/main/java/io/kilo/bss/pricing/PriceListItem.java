package io.kilo.bss.pricing;

import io.kilo.bss.product.Product;
import io.kilo.bss.servicedefinition.ServiceDefinition;
import jakarta.persistence.*;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.ToString;
import org.hibernate.annotations.GenericGenerator;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Pozycja cennika:
 * - powiązana z Product LUB ServiceDefinition (jedno z dwóch),
 * - zawiera cenę i walutę.
 */
@Entity
@Table(name = "price_list_items",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "ux_price_list_item_pl_product",
                        columnNames = {"price_list_id", "product_id"}
                ),
                @UniqueConstraint(
                        name = "ux_price_list_item_pl_service",
                        columnNames = {"price_list_id", "service_definition_id"}
                )
        })
@Getter
@NoArgsConstructor
@ToString
@EqualsAndHashCode(of = "id")
public class PriceListItem {

    @Id
    @GeneratedValue(generator = "uuid2")
    @GenericGenerator(name = "uuid2", strategy = "org.hibernate.id.UUIDGenerator")
    @Column(name = "id", nullable = false, updatable = false, columnDefinition = "uuid")
    private UUID id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "price_list_id", nullable = false, columnDefinition = "uuid")
    @ToString.Exclude
    private PriceList priceList;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "product_id", columnDefinition = "uuid")
    private Product product;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "service_definition_id", columnDefinition = "uuid")
    private ServiceDefinition serviceDefinition;

    @Column(name = "price", nullable = false, precision = 12, scale = 2)
    private BigDecimal price;

    @Column(name = "currency", nullable = false, length = 8)
    private String currency;

    public PriceListItem(PriceList priceList,
                         Product product,
                         ServiceDefinition serviceDefinition,
                         BigDecimal price,
                         String currency) {
        this.priceList = priceList;
        this.product = product;
        this.serviceDefinition = serviceDefinition;
        this.price = price;
        this.currency = currency;
        validate();
    }

    public void update(BigDecimal price, String currency) {
        if (price != null) {
            this.price = price;
        }
        if (currency != null && !currency.isBlank()) {
            this.currency = currency;
        }
        validate();
    }

    private void validate() {
        if (priceList == null) {
            throw new PriceListExceptions.ValidationException("PriceListItem must belong to a PriceList");
        }
        boolean hasProduct = product != null;
        boolean hasService = serviceDefinition != null;
        if (hasProduct == hasService) {
            throw new PriceListExceptions.ValidationException("PriceListItem must reference exactly one of Product or ServiceDefinition");
        }
        if (price == null || price.signum() < 0) {
            throw new PriceListExceptions.ValidationException("Price must be non-negative");
        }
        if (currency == null || currency.isBlank()) {
            throw new PriceListExceptions.ValidationException("Currency is required");
        }
    }
}