package io.kilo.bss.subscription;

import io.kilo.bss.coverage.CoverageNode;
import io.kilo.bss.coverage.CoverageNodeService;
import io.kilo.bss.customer.Customer;
import io.kilo.bss.customer.CustomerService;
import io.kilo.bss.pricing.PriceList;
import io.kilo.bss.pricing.PriceListExceptions;
import io.kilo.bss.pricing.PriceListRepository;
import io.kilo.bss.product.Product;
import io.kilo.bss.product.ProductService;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.UUID;

import static io.kilo.bss.subscription.Subscription.Status;

/**
 * SubscriptionService:
 * - tworzenie subskrypcji z pełną walidacją:
 *   - istniejący Customer / Product / CoverageNode,
 *   - coverage: CoverageNodeService.isCustomerCovered(...),
 *   - (Sprint 1) obecność ważnej pozycji w PriceList (jeśli podano),
 * - status machine: DRAFT -> ACTIVE -> SUSPENDED -> TERMINATED.
 */
@Service
@RequiredArgsConstructor
@Transactional
public class SubscriptionService {

    private final SubscriptionRepository subscriptionRepository;
    private final CustomerService customerService;
    private final ProductService productService;
    private final CoverageNodeService coverageNodeService;
    private final PriceListRepository priceListRepository;

    public Subscription create(CreateSubscriptionCommand cmd) {
        Customer customer = customerService.getById(cmd.customerId());
        Product product = productService.getById(cmd.productId());
        CoverageNode coverageNode = coverageNodeService.getById(cmd.coverageNodeId());

        // Coverage validation
        boolean covered = coverageNodeService.isCustomerCovered(coverageNode.getId(), customer.getId());
        if (!covered) {
            throw new SubscriptionExceptions.ValidationException("Customer is not covered by selected CoverageNode");
        }

        // Optional PriceList validation (Sprint 1: basic presence check if priceListId provided)
        if (cmd.priceListId() != null) {
            PriceList pl = priceListRepository.findById(cmd.priceListId())
                    .orElseThrow(() -> new PriceListExceptions.NotFoundException(cmd.priceListId()));
            // Future: verify PriceListItem exists for given product/period.
            if (cmd.startDate() != null
                    && pl.getValidFrom() != null
                    && cmd.startDate().isBefore(pl.getValidFrom())) {
                throw new SubscriptionExceptions.ValidationException("Subscription startDate is before PriceList validity");
            }
        }

        LocalDate startDate = cmd.startDate() != null ? cmd.startDate() : LocalDate.now();
        Subscription subscription = new Subscription(customer, product, coverageNode, startDate);
        return subscriptionRepository.save(subscription);
    }

    public Subscription getById(UUID id) {
        return subscriptionRepository.findById(id)
                .orElseThrow(() -> new SubscriptionExceptions.NotFoundException(id));
    }

    public void delete(UUID id) {
        Subscription sub = getById(id);
        subscriptionRepository.delete(sub);
    }

    // --- Status transitions ---

    public Subscription activate(UUID id) {
        Subscription sub = getById(id);
        sub.activate();
        return sub;
    }

    public Subscription suspend(UUID id) {
        Subscription sub = getById(id);
        sub.suspend();
        return sub;
    }

    public Subscription resume(UUID id) {
        Subscription sub = getById(id);
        sub.resume();
        return sub;
    }

    public Subscription terminate(UUID id, LocalDate terminationDate) {
        Subscription sub = getById(id);
        sub.terminate(terminationDate);
        return sub;
    }

    // --- DTO-like command ---

    public record CreateSubscriptionCommand(
            UUID customerId,
            UUID productId,
            UUID coverageNodeId,
            UUID priceListId,
            LocalDate startDate
    ) {
        public CreateSubscriptionCommand {
            if (customerId == null) {
                throw new SubscriptionExceptions.ValidationException("customerId is required");
            }
            if (productId == null) {
                throw new SubscriptionExceptions.ValidationException("productId is required");
            }
            if (coverageNodeId == null) {
                throw new SubscriptionExceptions.ValidationException("coverageNodeId is required");
            }
        }
    }
}