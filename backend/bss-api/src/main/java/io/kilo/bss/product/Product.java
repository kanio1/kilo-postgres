package io.kilo.bss.product;

import io.kilo.bss.servicedefinition.ServiceDefinition;
import jakarta.persistence.*;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.ToString;
import org.hibernate.annotations.GenericGenerator;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Produkt jako kompozycja ServiceDefinition.
 * W Sprint 1:
 * - musi zawierać co najmniej jedną usługę,
 * - jest podstawą dla PriceList i Subscription.
 */
@Entity
@Table(name = "products",
        indexes = {
                @Index(name = "ux_products_code", columnList = "code", unique = true)
        })
@Getter
@NoArgsConstructor
@ToString(exclude = "services")
@EqualsAndHashCode(of = "id")
public class Product {

    @Id
    @GeneratedValue(generator = "uuid2")
    @GenericGenerator(name = "uuid2", strategy = "org.hibernate.id.UUIDGenerator")
    @Column(name = "id", nullable = false, updatable = false, columnDefinition = "uuid")
    private UUID id;

    @Column(name = "code", nullable = false, unique = true, length = 64)
    private String code;

    @Column(name = "name", nullable = false, length = 255)
    private String name;

    @ManyToMany
    @JoinTable(
            name = "product_services",
            joinColumns = @JoinColumn(name = "product_id", columnDefinition = "uuid"),
            inverseJoinColumns = @JoinColumn(name = "service_definition_id", columnDefinition = "uuid")
    )
    private Set<ServiceDefinition> services = new HashSet<>();

    public Product(String code, String name, Set<ServiceDefinition> services) {
        this.code = code;
        this.name = name;
        setServices(services);
    }

    public void rename(String name) {
        if (name != null && !name.isBlank()) {
            this.name = name;
        }
    }

    public void setServices(Set<ServiceDefinition> services) {
        if (services == null || services.isEmpty()) {
            throw new ProductExceptions.ValidationException("Product must contain at least one ServiceDefinition");
        }
        this.services.clear();
        this.services.addAll(services);
    }

    public void replaceServices(Set<ServiceDefinition> services) {
        setServices(services);
    }
}