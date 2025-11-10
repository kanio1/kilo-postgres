package io.kilo.bss.product;

import io.kilo.bss.servicedefinition.ServiceDefinition;
import io.kilo.bss.servicedefinition.ServiceDefinitionRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Serwis domenowy dla Product:
 * - pilnuje unikalności code,
 * - zapewnia min. 1 ServiceDefinition w produkcie,
 * - przygotowuje dane pod PriceList/Subscription.
 */
@Service
@RequiredArgsConstructor
@Transactional
public class ProductService {

    private final ProductRepository productRepository;
    private final ServiceDefinitionRepository serviceDefinitionRepository;

    public Product create(String code, String name, List<UUID> serviceDefinitionIds) {
        validateBasic(code, name);
        if (productRepository.existsByCode(code)) {
            throw new ProductExceptions.DuplicateCodeException(code);
        }

        Set<ServiceDefinition> services = loadServices(serviceDefinitionIds);
        Product product = new Product(code, name, services);
        return productRepository.save(product);
    }

    public Product update(UUID id, String name, List<UUID> serviceDefinitionIds) {
        Product product = getById(id);

        if (name != null && !name.isBlank()) {
            product.rename(name);
        }

        if (serviceDefinitionIds != null) {
            Set<ServiceDefinition> services = loadServices(serviceDefinitionIds);
            product.replaceServices(services);
        }

        return product;
    }

    public Product getById(UUID id) {
        return productRepository.findById(id)
                .orElseThrow(() -> new ProductExceptions.NotFoundException(id.toString()));
    }

    public List<Product> getAll() {
        return productRepository.findAll();
    }

    public void delete(UUID id) {
        if (!productRepository.existsById(id)) {
            throw new ProductExceptions.NotFoundException(id.toString());
        }
        // W Sprint 1 brak jeszcze walidacji powiązań z Subscription (dojdzie przy implementacji Subscriptions).
        productRepository.deleteById(id);
    }

    private void validateBasic(String code, String name) {
        if (code == null || code.isBlank()) {
            throw new ProductExceptions.ValidationException("Product code is required");
        }
        if (name == null || name.isBlank()) {
            throw new ProductExceptions.ValidationException("Product name is required");
        }
    }

    private Set<ServiceDefinition> loadServices(List<UUID> serviceIds) {
        if (serviceIds == null || serviceIds.isEmpty()) {
            throw new ProductExceptions.ValidationException("Product must contain at least one ServiceDefinition");
        }
        List<ServiceDefinition> defs = serviceDefinitionRepository.findAllById(serviceIds);
        if (defs.isEmpty() || defs.size() != new HashSet<>(serviceIds).size()) {
            throw new ProductExceptions.ValidationException("All referenced ServiceDefinitions must exist");
        }
        return new HashSet<>(defs);
    }
}