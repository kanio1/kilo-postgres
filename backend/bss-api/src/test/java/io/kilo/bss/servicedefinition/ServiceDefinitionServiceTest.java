package io.kilo.bss.servicedefinition;

import io.kilo.bss.servicedefinition.ServiceDefinition.Type;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.UUID;

import static io.kilo.bss.servicedefinition.ServiceDefinitionExceptions.DuplicateCodeException;
import static io.kilo.bss.servicedefinition.ServiceDefinitionExceptions.NotFoundException;
import static io.kilo.bss.servicedefinition.ServiceDefinitionExceptions.ValidationException;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

/**
 * Unit tests for ServiceDefinitionService.
 */
class ServiceDefinitionServiceTest {

    private final ServiceDefinitionRepository repository = mock(ServiceDefinitionRepository.class);
    private final ServiceDefinitionService service = new ServiceDefinitionService(repository);

    @Test
    @DisplayName("create() should persist valid definition")
    void create_valid() {
        String code = "INTERNET_100M";
        Type type = Type.INTERNET;
        String params = "{\"speed\":\"100M\"}";

        when(repository.existsByCode(code)).thenReturn(false);
        when(repository.save(any(ServiceDefinition.class))).thenAnswer(inv -> inv.getArgument(0));

        ServiceDefinition result = service.create(code, type, params);

        assertThat(result.getCode()).isEqualTo(code);
        assertThat(result.getType()).isEqualTo(type);
        assertThat(result.getParamsJson()).isEqualTo(params);
        verify(repository).save(any(ServiceDefinition.class));
    }

    @Test
    @DisplayName("create() should fail when code blank")
    void create_blankCode() {
        assertThatThrownBy(() -> service.create("  ", Type.INTERNET, "{}"))
                .isInstanceOf(ValidationException.class);
    }

    @Test
    @DisplayName("create() should fail when type null")
    void create_nullType() {
        assertThatThrownBy(() -> service.create("CODE", null, "{}"))
                .isInstanceOf(ValidationException.class);
    }

    @Test
    @DisplayName("create() should fail on duplicate code")
    void create_duplicateCode() {
        when(repository.existsByCode("CODE")).thenReturn(true);

        assertThatThrownBy(() -> service.create("CODE", Type.INTERNET, "{}"))
                .isInstanceOf(DuplicateCodeException.class);
    }

    @Test
    @DisplayName("getById() should return definition when exists")
    void getById_found() {
        UUID id = UUID.randomUUID();
        ServiceDefinition def = new ServiceDefinition("C", Type.IPTV, "{}");
        when(repository.findById(id)).thenReturn(Optional.of(def));

        ServiceDefinition result = service.getById(id);

        assertThat(result).isSameAs(def);
    }

    @Test
    @DisplayName("getById() should throw when not found")
    void getById_notFound() {
        UUID id = UUID.randomUUID();
        when(repository.findById(id)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getById(id))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    @DisplayName("update() should modify type and params")
    void update_modifies() {
        UUID id = UUID.randomUUID();
        ServiceDefinition def = new ServiceDefinition("CODE", Type.IPTV, "{}");
        when(repository.findById(id)).thenReturn(Optional.of(def));

        ServiceDefinition updated = service.update(id, Type.VOIP, "{\"k\":\"v\"}");

        assertThat(updated.getType()).isEqualTo(Type.VOIP);
        assertThat(updated.getParamsJson()).isEqualTo("{\"k\":\"v\"}");
    }

    @Test
    @DisplayName("delete() should remove existing definition")
    void delete_existing() {
        UUID id = UUID.randomUUID();
        when(repository.existsById(id)).thenReturn(true);

        service.delete(id);

        verify(repository).deleteById(id);
    }

    @Test
    @DisplayName("delete() should fail for missing definition")
    void delete_missing() {
        UUID id = UUID.randomUUID();
        when(repository.existsById(id)).thenReturn(false);

        assertThatThrownBy(() -> service.delete(id))
                .isInstanceOf(NotFoundException.class);
    }
}