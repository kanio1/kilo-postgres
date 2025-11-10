package io.kilo.bss.pricing;

import jakarta.persistence.*;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.ToString;
import org.hibernate.annotations.GenericGenerator;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * PriceList - zbiór pozycji cennikowych dla produktów/usług.
 * W Sprint 1:
 * - prosty model: nazwa + okres obowiązywania + pozycje (PriceListItem),
 * - walidacja zakresów dat oraz unikalności kombinacji (priceList, product/service).
 */
@Entity
@Table(name = "price_lists")
@Getter
@NoArgsConstructor
@ToString(exclude = "items")
@EqualsAndHashCode(of = "id")
public class PriceList {

    @Id
    @GeneratedValue(generator = "uuid2")
    @GenericGenerator(name = "uuid2", strategy = "org.hibernate.id.UUIDGenerator")
    @Column(name = "id", nullable = false, updatable = false, columnDefinition = "uuid")
    private UUID id;

    @Column(name = "name", nullable = false, length = 255)
    private String name;

    @Column(name = "valid_from", nullable = false)
    private LocalDate validFrom;

    @Column(name = "valid_to")
    private LocalDate validTo;

    @OneToMany(mappedBy = "priceList", cascade = CascadeType.ALL, orphanRemoval = true)
    private Set<PriceListItem> items = new HashSet<>();

    public PriceList(String name, LocalDate validFrom, LocalDate validTo) {
        this.name = name;
        this.validFrom = validFrom;
        this.validTo = validTo;
        validateDates();
    }

    public void update(String name, LocalDate validFrom, LocalDate validTo) {
        if (name != null && !name.isBlank()) {
            this.name = name;
        }
        if (validFrom != null) {
            this.validFrom = validFrom;
        }
        if (validTo != null || this.validTo != null) {
            this.validTo = validTo;
        }
        validateDates();
    }

    private void validateDates() {
        if (validFrom == null) {
            throw new PriceListExceptions.ValidationException("validFrom is required");
        }
        if (validTo != null && validTo.isBefore(validFrom)) {
            throw new PriceListExceptions.ValidationException("validTo must be after or equal to validFrom");
        }
    }

    void addItem(PriceListItem item) {
        items.add(item);
    }

    void removeItem(PriceListItem item) {
        items.remove(item);
    }
}