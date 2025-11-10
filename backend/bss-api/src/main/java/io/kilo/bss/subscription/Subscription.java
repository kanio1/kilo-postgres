package io.kilo.bss.subscription;

import io.kilo.bss.coverage.CoverageNode;
import io.kilo.bss.customer.Customer;
import io.kilo.bss.product.Product;
import jakarta.persistence.*;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.ToString;
import org.hibernate.annotations.GenericGenerator;

import java.time.LocalDate;
import java.util.UUID;

/**
 * Subscription:
 * - powiązana z Customer, Product, CoverageNode,
 * - kontrolowana przez status machine (DRAFT -> ACTIVE -> SUSPENDED -> TERMINATED),
 * - w Sprint 1: walidacje istnienia encji + coverage + (docelowo) spójność z PriceList.
 */
@Entity
@Table(name = "subscriptions")
@Getter
@NoArgsConstructor
@ToString
@EqualsAndHashCode(of = "id")
public class Subscription {

    public enum Status {
        DRAFT,
        ACTIVE,
        SUSPENDED,
        TERMINATED
    }

    @Id
    @GeneratedValue(generator = "uuid2")
    @GenericGenerator(name = "uuid2", strategy = "org.hibernate.id.UUIDGenerator")
    @Column(name = "id", nullable = false, updatable = false, columnDefinition = "uuid")
    private UUID id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "customer_id", nullable = false, columnDefinition = "uuid")
    @ToString.Exclude
    private Customer customer;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "product_id", nullable = false, columnDefinition = "uuid")
    @ToString.Exclude
    private Product product;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "coverage_node_id", nullable = false, columnDefinition = "uuid")
    @ToString.Exclude
    private CoverageNode coverageNode;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 32)
    private Status status;

    @Column(name = "start_date", nullable = false)
    private LocalDate startDate;

    @Column(name = "end_date")
    private LocalDate endDate;

    public Subscription(Customer customer,
                        Product product,
                        CoverageNode coverageNode,
                        LocalDate startDate) {
        this.customer = customer;
        this.product = product;
        this.coverageNode = coverageNode;
        this.startDate = startDate != null ? startDate : LocalDate.now();
        this.status = Status.DRAFT;
    }

    public void activate() {
        if (status == Status.TERMINATED) {
            throw new SubscriptionExceptions.InvalidTransitionException(status, Status.ACTIVE);
        }
        if (status == Status.ACTIVE) {
            return;
        }
        this.status = Status.ACTIVE;
    }

    public void suspend() {
        if (status != Status.ACTIVE) {
            throw new SubscriptionExceptions.InvalidTransitionException(status, Status.SUSPENDED);
        }
        this.status = Status.SUSPENDED;
    }

    public void resume() {
        if (status != Status.SUSPENDED) {
            throw new SubscriptionExceptions.InvalidTransitionException(status, Status.ACTIVE);
        }
        this.status = Status.ACTIVE;
    }

    public void terminate(LocalDate terminationDate) {
        if (status == Status.TERMINATED) {
            return;
        }
        if (terminationDate == null) {
            terminationDate = LocalDate.now();
        }
        if (terminationDate.isBefore(startDate)) {
            throw new SubscriptionExceptions.ValidationException("Termination date cannot be before startDate");
        }
        this.status = Status.TERMINATED;
        this.endDate = terminationDate;
    }
}