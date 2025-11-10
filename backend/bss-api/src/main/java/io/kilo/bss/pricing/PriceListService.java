package io.kilo.bss.pricing;

import io.kilo.bss.product.Product;
import io.kilo.bss.product.ProductRepository;
import io.kilo.bss.servicedefinition.ServiceDefinition;
import io.kilo.bss.servicedefinition.ServiceDefinitionRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * Serwis domenowy dla PriceList i PriceListItem:
 * - tworzenie/aktualizacja cenników,
 * - dodawanie pozycji dla Product lub ServiceDefinition,
 * - proste walidacje spójności do wykorzystania przez Subscription.
 */
@Service
@RequiredArgsConstructor
@Transactional
public class PriceListService {

    private final PriceListRepository priceListRepository;
    private final ProductRepository productRepository;
    private final ServiceDefinitionRepository serviceDefinitionRepository;

    public PriceList create(String name, LocalDate validFrom, LocalDate validTo) {
        PriceList pl = new PriceList(name, validFrom, validTo);
        return priceListRepository.save(pl);
    }

    public PriceList update(UUID id, String name, LocalDate validFrom, LocalDate validTo) {
        PriceList pl = getById(id);
        pl.update(name, validFrom, validTo);
        return pl;
    }

    public PriceList getById(UUID id) {
        return priceListRepository.findById(id)
                .orElseThrow(() -> new PriceListExceptions.NotFoundException(id));
    }

    public List<PriceList> getAll() {
        return priceListRepository.findAll();
    }

    public void delete(UUID id) {
        PriceList pl = getById(id);
        priceListRepository.delete(pl);
    }

    public PriceListItem addProductItem(UUID priceListId,
                                        UUID productId,
                                        BigDecimal price,
                                        String currency) {
        PriceList pl = getById(priceListId);
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new PriceListExceptions.ValidationException("Product not found for id=" + productId));

        PriceListItem item = new PriceListItem(pl, product, null, price, currency);
        pl.addItem(item);
        return item;
    }

    public PriceListItem addServiceItem(UUID priceListId,
                                        UUID serviceDefinitionId,
                                        BigDecimal price,
                                        String currency) {
        PriceList pl = getById(priceListId);
        ServiceDefinition sd = serviceDefinitionRepository.findById(serviceDefinitionId)
                .orElseThrow(() -> new PriceListExceptions.ValidationException("ServiceDefinition not found for id=" + serviceDefinitionId));

        PriceListItem item = new PriceListItem(pl, null, sd, price, currency);
        pl.addItem(item);
        return item;
    }

    public void removeItem(UUID priceListId, UUID itemId) {
        PriceList pl = getById(priceListId);
        PriceListItem item = pl.getItems().stream()
                .filter(i -> i.getId().equals(itemId))
                .findFirst()
                .orElseThrow(() -> new PriceListExceptions.ItemNotFoundException(itemId));
        pl.removeItem(item);
    }
}