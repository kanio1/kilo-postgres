package io.kilo.bss.product;

import io.kilo.bss.servicedefinition.ServiceDefinition;
import io.kilo.bss.servicedefinition.ServiceDefinitionRepository;
import io.kilo.bss.servicedefinition.ServiceDefinition.Type;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static io.kilo.bss.product.ProductExceptions.DuplicateCodeException;
import static io.kilo.bss.product.ProductExceptions.NotFoundException;
import static io.kilo.bss.product.ProductExceptions.ValidationException;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

/**
 * Unit tests for ProductService.
 */
class ProductServiceTest {

    private final ProductRepository productRepository = mock(ProductRepository.class);
    private final ServiceDefinitionRepository serviceDefinitionRepository = mock(ServiceDefinitionRepository.class);
    private final ProductService service = new ProductService(productRepository, serviceDefinitionRepository);

    @Test
    @DisplayName("create() should create product with at least one existing ServiceDefinition")
    void create_valid() {
        String code = "BUNDLE_1";
        String name = "Bundle 1";
        UUID sdId = UUID.randomUUID();

        ServiceDefinition sd = new ServiceDefinition("S1", Type.INTERNET, "{}");
        setId(sd, sdId);

        when(productRepository.existsByCode(code)).thenReturn(false);
        when(serviceDefinitionRepository.findAllById(List.of(sdId))).thenReturn(List.of(sd));
        when(productRepository.save(any(Product.class))).thenAnswer(inv -> inv.getArgument(0));

        Product result = service.create(code, name, List.of(sdId));

        assertThat(result.getCode()).isEqualTo(code);
        assertThat(result.getName()).isEqualTo(name);
        assertThat(result.getServices()).contains(sd);
    }

    @Test
    @DisplayName("create() should fail when code missing")
    void create_missingCode() {
        assertThatThrownBy(() -> service.create("  ", "Name", List.of(UUID.randomUUID())))
                .isInstanceOf(ValidationException.class);
    }

    @Test
    @DisplayName("create() should fail when name missing")
    void create_missingName() {
        assertThatThrownBy(() -> service.create("CODE", " ", List.of(UUID.randomUUID())))
                .isInstanceOf(ValidationException.class);
    }

    @Test
    @DisplayName("create() should fail on duplicate code")
    void create_duplicateCode() {
        when(productRepository.existsByCode("CODE")).thenReturn(true);

        assertThatThrownBy(() -> service.create("CODE", "Name", List.of(UUID.randomUUID())))
                .isInstanceOf(DuplicateCodeException.class);
    }

    @Test
    @DisplayName("create() should fail when no service ids")
    void create_noServices() {
        assertThatThrownBy(() -> service.create("CODE", "Name", List.of()))
                .isInstanceOf(ValidationException.class);
    }

    @Test
    @DisplayName("create() should fail when some services missing")
    void create_missingServiceDefinitions() {
        UUID sdId = UUID.randomUUID();
        when(serviceDefinitionRepository.findAllById(List.of(sdId))).thenReturn(List.of());

        assertThatThrownBy(() -> service.create("CODE", "Name", List.of(sdId)))
                .isInstanceOf(ValidationException.class);
    }

    @Test
    @DisplayName("getById() should return when exists")
    void getById_found() {
        UUID id = UUID.randomUUID();
        Product product = new Product("CODE", "Name", fakeServices());
        when(productRepository.findById(id)).thenReturn(Optional.of(product));

        Product result = service.getById(id);

        assertThat(result).isSameAs(product);
    }

    @Test
    @DisplayName("getById() should throw when not found")
    void getById_notFound() {
        UUID id = UUID.randomUUID();
        when(productRepository.findById(id)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getById(id))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    @DisplayName("update() should rename and replace services")
    void update_renameAndReplaceServices() {
        UUID id = UUID.randomUUID();
        UUID sdId = UUID.randomUUID();

        ServiceDefinition existingSd = new ServiceDefinition("S1", Type.INTERNET, "{}");
        setId(existingSd, sdId);

        Product product = new Product("CODE", "Old", Set.of(existingSd));
        when(productRepository.findById(id)).thenReturn(Optional.of(product));
        when(serviceDefinitionRepository.findAllById(List.of(sdId))).thenReturn(List.of(existingSd));

        Product updated = service.update(id, "NewName", List.of(sdId));

        assertThat(updated.getName()).isEqualTo("NewName");
        assertThat(updated.getServices()).containsExactly(existingSd);
    }

    @Test
    @DisplayName("delete() should delete existing product")
    void delete_existing() {
        UUID id = UUID.randomUUID();
        when(productRepository.existsById(id)).thenReturn(true);

        service.delete(id);

        verify(productRepository).deleteById(id);
    }

    @Test
    @DisplayName("delete() should fail when missing")
    void delete_missing() {
        UUID id = UUID.randomUUID();
        when(productRepository.existsById(id)).thenReturn(false);

        assertThatThrownBy(() -> service.delete(id))
                .isInstanceOf(NotFoundException.class);
    }

    private Set<ServiceDefinition> fakeServices() {
        ServiceDefinition s = new ServiceDefinition("S1", Type.INTERNET, "{}");
        setId(s, UUID.randomUUID());
        return Set.of(s);
    }

    private void setId(ServiceDefinition def, UUID id) {
        try {
            var f = ServiceDefinition.class.getDeclaredField("id");
            f.setAccessible(true);
            f.set(def, id);
        } catch (Exception ignored) {
        }
    }
}