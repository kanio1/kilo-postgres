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
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

import static io.kilo.bss.subscription.Subscription.Status.*;
import static io.kilo.bss.subscription.SubscriptionExceptions.InvalidTransitionException;
import static io.kilo.bss.subscription.SubscriptionExceptions.NotFoundException;
import static io.kilo.bss.subscription.SubscriptionExceptions.ValidationException;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

/**
 * Unit tests for SubscriptionService.
 * Covers:
 * - poprawne utworzenie subskrypcji
 * - brak coverage
 * - walidacje PriceList (obecność, zakres dat)
 * - przejścia statusów i błędne przejścia
 */
class SubscriptionServiceTest {

    private final SubscriptionRepository subscriptionRepository = mock(SubscriptionRepository.class);
    private final CustomerService customerService = mock(CustomerService.class);
    private final ProductService productService = mock(ProductService.class);
    private final CoverageNodeService coverageNodeService = mock(CoverageNodeService.class);
    private final PriceListRepository priceListRepository = mock(PriceListRepository.class);

    private final SubscriptionService service = new SubscriptionService(
            subscriptionRepository,
            customerService,
            productService,
            coverageNodeService,
            priceListRepository
    );

    @Nested
    class CreateTests {

        @Test
        @DisplayName("should create subscription when customer/product/coverage exist and coverage ok")
        void create_happyPath() {
            UUID customerId = UUID.randomUUID();
            UUID productId = UUID.randomUUID();
            UUID coverageNodeId = UUID.randomUUID();
            UUID priceListId = UUID.randomUUID();
            LocalDate start = LocalDate.of(2025, 1, 10);

            Customer customer = mock(Customer.class);
            Product product = mock(Product.class);
            CoverageNode node = mock(CoverageNode.class);
            PriceList priceList = mock(PriceList.class);

            when(customerService.getById(customerId)).thenReturn(customer);
            when(productService.getById(productId)).thenReturn(product);
            when(coverageNodeService.getById(coverageNodeId)).thenReturn(node);
            when(coverageNodeService.isCustomerCovered(coverageNodeId, customerId)).thenReturn(true);
            when(priceListRepository.findById(priceListId)).thenReturn(Optional.of(priceList));
            when(priceList.getValidFrom()).thenReturn(start.minusDays(1));
            when(subscriptionRepository.save(any(Subscription.class)))
                    .thenAnswer(inv -> inv.getArgument(0));

            SubscriptionService.CreateSubscriptionCommand cmd =
                    new SubscriptionService.CreateSubscriptionCommand(
                            customerId,
                            productId,
                            coverageNodeId,
                            priceListId,
                            start
                    );

            Subscription sub = service.create(cmd);

            assertThat(sub.getCustomer()).isSameAs(customer);
            assertThat(sub.getProduct()).isSameAs(product);
            assertThat(sub.getCoverageNode()).isSameAs(node);
            assertThat(sub.getStartDate()).isEqualTo(start);
            assertThat(sub.getStatus()).isEqualTo(Subscription.Status.DRAFT);
        }

        @Test
        @DisplayName("should fail when customer not covered by coverage node")
        void create_notCovered() {
            UUID customerId = UUID.randomUUID();
            UUID productId = UUID.randomUUID();
            UUID coverageNodeId = UUID.randomUUID();

            when(customerService.getById(customerId)).thenReturn(mock(Customer.class));
            when(productService.getById(productId)).thenReturn(mock(Product.class));
            when(coverageNodeService.getById(coverageNodeId)).thenReturn(mock(CoverageNode.class));
            when(coverageNodeService.isCustomerCovered(coverageNodeId, customerId)).thenReturn(false);

            SubscriptionService.CreateSubscriptionCommand cmd =
                    new SubscriptionService.CreateSubscriptionCommand(
                            customerId,
                            productId,
                            coverageNodeId,
                            null,
                            LocalDate.now()
                    );

            assertThatThrownBy(() -> service.create(cmd))
                    .isInstanceOf(ValidationException.class)
                    .hasMessageContaining("not covered");
        }

        @Test
        @DisplayName("should fail when priceListId provided but PriceList not found (with valid coverage)")
        void create_priceListMissing() {
            UUID customerId = UUID.randomUUID();
            UUID productId = UUID.randomUUID();
            UUID coverageNodeId = UUID.randomUUID();
            UUID priceListId = UUID.randomUUID();

            when(customerService.getById(customerId)).thenReturn(mock(Customer.class));
            when(productService.getById(productId)).thenReturn(mock(Product.class));
            when(coverageNodeService.getById(coverageNodeId)).thenReturn(mock(CoverageNode.class));
            when(coverageNodeService.isCustomerCovered(coverageNodeId, customerId)).thenReturn(true);
            when(priceListRepository.findById(priceListId)).thenReturn(Optional.empty());

            SubscriptionService.CreateSubscriptionCommand cmd =
                    new SubscriptionService.CreateSubscriptionCommand(
                            customerId,
                            productId,
                            coverageNodeId,
                            priceListId,
                            LocalDate.now()
                    );

            assertThatThrownBy(() -> service.create(cmd))
                    .isInstanceOf(PriceListExceptions.NotFoundException.class);
        }

        @Test
        @DisplayName("should fail when startDate before PriceList.validFrom (with valid coverage)")
        void create_startBeforePriceList() {
            UUID customerId = UUID.randomUUID();
            UUID productId = UUID.randomUUID();
            UUID coverageNodeId = UUID.randomUUID();
            UUID priceListId = UUID.randomUUID();

            Customer customer = mock(Customer.class);
            Product product = mock(Product.class);
            CoverageNode node = mock(CoverageNode.class);
            PriceList priceList = mock(PriceList.class);

            LocalDate start = LocalDate.of(2025, 1, 1);
            LocalDate plFrom = LocalDate.of(2025, 1, 5);

            when(customerService.getById(customerId)).thenReturn(customer);
            when(productService.getById(productId)).thenReturn(product);
            when(coverageNodeService.getById(coverageNodeId)).thenReturn(node);
            when(coverageNodeService.isCustomerCovered(coverageNodeId, customerId)).thenReturn(true);
            when(priceListRepository.findById(priceListId)).thenReturn(Optional.of(priceList));
            when(priceList.getValidFrom()).thenReturn(plFrom);

            SubscriptionService.CreateSubscriptionCommand cmd =
                    new SubscriptionService.CreateSubscriptionCommand(
                            customerId,
                            productId,
                            coverageNodeId,
                            priceListId,
                            start
                    );

            assertThatThrownBy(() -> service.create(cmd))
                    .isInstanceOf(ValidationException.class)
                    .hasMessageContaining("before PriceList validity");
        }

        @Test
        @DisplayName("CreateSubscriptionCommand should validate required ids")
        void command_validatesIds() {
            UUID any = UUID.randomUUID();

            assertThatThrownBy(() ->
                    new SubscriptionService.CreateSubscriptionCommand(null, any, any, null, null)
            ).isInstanceOf(ValidationException.class);

            assertThatThrownBy(() ->
                    new SubscriptionService.CreateSubscriptionCommand(any, null, any, null, null)
            ).isInstanceOf(ValidationException.class);

            assertThatThrownBy(() ->
                    new SubscriptionService.CreateSubscriptionCommand(any, any, null, null, null)
            ).isInstanceOf(ValidationException.class);
        }
    }

    @Nested
    class StatusTransitionsTests {

        @Test
        @DisplayName("activate() from DRAFT should set ACTIVE")
        void activate_fromDraft() {
            UUID id = UUID.randomUUID();
            Subscription sub = mock(Subscription.class);

            when(subscriptionRepository.findById(id)).thenReturn(Optional.of(sub));

            service.activate(id);

            verify(sub).activate();
        }

        @Test
        @DisplayName("suspend() from ACTIVE should delegate and fail otherwise via entity")
        void suspend() {
            UUID id = UUID.randomUUID();
            Subscription sub = mock(Subscription.class);
            when(subscriptionRepository.findById(id)).thenReturn(Optional.of(sub));

            service.suspend(id);

            verify(sub).suspend();
        }

        @Test
        @DisplayName("resume() from SUSPENDED should delegate")
        void resume() {
            UUID id = UUID.randomUUID();
            Subscription sub = mock(Subscription.class);
            when(subscriptionRepository.findById(id)).thenReturn(Optional.of(sub));

            service.resume(id);

            verify(sub).resume();
        }

        @Test
        @DisplayName("terminate() should delegate and set TERMINATED in entity")
        void terminate() {
            UUID id = UUID.randomUUID();
            Subscription sub = mock(Subscription.class);
            when(subscriptionRepository.findById(id)).thenReturn(Optional.of(sub));

            LocalDate terminationDate = LocalDate.now();

            service.terminate(id, terminationDate);

            verify(sub).terminate(terminationDate);
        }

        @Test
        @DisplayName("status operations should fail when subscription not found")
        void status_notFound() {
            UUID id = UUID.randomUUID();
            when(subscriptionRepository.findById(id)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.activate(id))
                    .isInstanceOf(NotFoundException.class);
            assertThatThrownBy(() -> service.suspend(id))
                    .isInstanceOf(NotFoundException.class);
            assertThatThrownBy(() -> service.resume(id))
                    .isInstanceOf(NotFoundException.class);
            assertThatThrownBy(() -> service.terminate(id, null))
                    .isInstanceOf(NotFoundException.class);
        }

        @Test
        @DisplayName("entity terminate() should reject termination before startDate")
        void entity_terminate_invalidDate() {
            Customer c = mock(Customer.class);
            Product p = mock(Product.class);
            CoverageNode n = mock(CoverageNode.class);

            Subscription sub = new Subscription(c, p, n, LocalDate.of(2025, 1, 10));

            assertThatThrownBy(() ->
                    sub.terminate(LocalDate.of(2025, 1, 5))
            ).isInstanceOf(ValidationException.class);
        }

        @Test
        @DisplayName("entity invalid transitions raise InvalidTransitionException")
        void entity_invalidTransitions() {
            Customer c = mock(Customer.class);
            Product p = mock(Product.class);
            CoverageNode n = mock(CoverageNode.class);

            Subscription terminated = new Subscription(c, p, n, LocalDate.now());
            terminated.terminate(LocalDate.now());

            assertThatThrownBy(terminated::activate)
                    .isInstanceOf(InvalidTransitionException.class);
        }
    }
}