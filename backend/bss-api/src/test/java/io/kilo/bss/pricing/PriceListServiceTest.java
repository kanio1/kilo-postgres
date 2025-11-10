package io.kilo.bss.pricing;

import io.kilo.bss.product.Product;
import io.kilo.bss.product.ProductRepository;
import io.kilo.bss.servicedefinition.ServiceDefinition;
import io.kilo.bss.servicedefinition.ServiceDefinitionRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

import static io.kilo.bss.pricing.PriceListExceptions.ItemNotFoundException;
import static io.kilo.bss.pricing.PriceListExceptions.NotFoundException;
import static io.kilo.bss.pricing.PriceListExceptions.ValidationException;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

/**
 * Unit tests for PriceListService and PriceList/PriceListItem behavior.
 */
class PriceListServiceTest {

    private final PriceListRepository priceListRepository = mock(PriceListRepository.class);
    private final ProductRepository productRepository = mock(ProductRepository.class);
    private final ServiceDefinitionRepository serviceDefinitionRepository = mock(ServiceDefinitionRepository.class);

    private final PriceListService service =
            new PriceListService(priceListRepository, productRepository, serviceDefinitionRepository);

    @Test
    @DisplayName("create() should persist valid PriceList with correct dates")
    void create_valid() {
        LocalDate from = LocalDate.of(2025, 1, 1);
        LocalDate to = LocalDate.of(2025, 12, 31);

        when(priceListRepository.save(any(PriceList.class))).thenAnswer(inv -> inv.getArgument(0));

        PriceList pl = service.create("Standard", from, to);

        assertThat(pl.getName()).isEqualTo("Standard");
        assertThat(pl.getValidFrom()).isEqualTo(from);
        assertThat(pl.getValidTo()).isEqualTo(to);
        verify(priceListRepository).save(any(PriceList.class));
    }

    @Test
    @DisplayName("create() should fail when validFrom is null")
    void create_missingValidFrom() {
        assertThatThrownBy(() -> service.create("Standard", null, null))
                .isInstanceOf(ValidationException.class);
    }

    @Test
    @DisplayName("create() should fail when validTo before validFrom")
    void create_invalidDateRange() {
        LocalDate from = LocalDate.of(2025, 2, 1);
        LocalDate to = LocalDate.of(2025, 1, 31);

        assertThatThrownBy(() -> service.create("Standard", from, to))
                .isInstanceOf(ValidationException.class);
    }

    @Test
    @DisplayName("getById() should throw when PriceList not found")
    void getById_notFound() {
        UUID id = UUID.randomUUID();
        when(priceListRepository.findById(id)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getById(id))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    @DisplayName("addProductItem() should create item when PriceList and Product exist")
    void addProductItem_valid() {
        UUID plId = UUID.randomUUID();
        UUID productId = UUID.randomUUID();
        PriceList pl = new PriceList("PL", LocalDate.now(), null);
        Product product = mock(Product.class);

        when(priceListRepository.findById(plId)).thenReturn(Optional.of(pl));
        when(productRepository.findById(productId)).thenReturn(Optional.of(product));

        PriceListItem item = service.addProductItem(plId, productId, new BigDecimal("10.00"), "PLN");

        assertThat(item.getPriceList()).isSameAs(pl);
        assertThat(item.getProduct()).isSameAs(product);
        assertThat(item.getServiceDefinition()).isNull();
        assertThat(item.getPrice()).isEqualByComparingTo("10.00");
        assertThat(pl.getItems()).contains(item);
    }

    @Test
    @DisplayName("addProductItem() should fail when Product missing")
    void addProductItem_missingProduct() {
        UUID plId = UUID.randomUUID();
        UUID productId = UUID.randomUUID();
        PriceList pl = new PriceList("PL", LocalDate.now(), null);

        when(priceListRepository.findById(plId)).thenReturn(Optional.of(pl));
        when(productRepository.findById(productId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.addProductItem(plId, productId, BigDecimal.ONE, "PLN"))
                .isInstanceOf(ValidationException.class)
                .hasMessageContaining("Product not found");
    }

    @Test
    @DisplayName("addServiceItem() should create item when ServiceDefinition exists")
    void addServiceItem_valid() {
        UUID plId = UUID.randomUUID();
        UUID sdId = UUID.randomUUID();
        PriceList pl = new PriceList("PL", LocalDate.now(), null);
        ServiceDefinition sd = mock(ServiceDefinition.class);

        when(priceListRepository.findById(plId)).thenReturn(Optional.of(pl));
        when(serviceDefinitionRepository.findById(sdId)).thenReturn(Optional.of(sd));

        PriceListItem item = service.addServiceItem(plId, sdId, new BigDecimal("5.00"), "PLN");

        assertThat(item.getPriceList()).isSameAs(pl);
        assertThat(item.getServiceDefinition()).isSameAs(sd);
        assertThat(item.getProduct()).isNull();
        assertThat(pl.getItems()).contains(item);
    }

    @Test
    @DisplayName("addServiceItem() should fail when ServiceDefinition missing")
    void addServiceItem_missingServiceDefinition() {
        UUID plId = UUID.randomUUID();
        UUID sdId = UUID.randomUUID();
        PriceList pl = new PriceList("PL", LocalDate.now(), null);

        when(priceListRepository.findById(plId)).thenReturn(Optional.of(pl));
        when(serviceDefinitionRepository.findById(sdId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.addServiceItem(plId, sdId, BigDecimal.ONE, "PLN"))
                .isInstanceOf(ValidationException.class)
                .hasMessageContaining("ServiceDefinition not found");
    }

    @Test
    @DisplayName("removeItem() should remove existing item from PriceList")
    void removeItem_existing() {
        UUID plId = UUID.randomUUID();
        UUID itemId = UUID.randomUUID();

        PriceList pl = new PriceList("PL", LocalDate.now(), null);
        PriceListItem item = new PriceListItem(pl, null, mock(ServiceDefinition.class), BigDecimal.ONE, "PLN");
        setId(item, itemId);
        pl.addItem(item);

        when(priceListRepository.findById(plId)).thenReturn(Optional.of(pl));

        service.removeItem(plId, itemId);

        assertThat(pl.getItems()).doesNotContain(item);
    }

    @Test
    @DisplayName("removeItem() should fail when item not found")
    void removeItem_missing() {
        UUID plId = UUID.randomUUID();
        UUID itemId = UUID.randomUUID();

        PriceList pl = new PriceList("PL", LocalDate.now(), null);
        when(priceListRepository.findById(plId)).thenReturn(Optional.of(pl));

        assertThatThrownBy(() -> service.removeItem(plId, itemId))
                .isInstanceOf(ItemNotFoundException.class);
    }

    private void setId(PriceListItem item, UUID id) {
        try {
            var f = PriceListItem.class.getDeclaredField("id");
            f.setAccessible(true);
            f.set(item, id);
        } catch (Exception ignored) {
        }
    }
}