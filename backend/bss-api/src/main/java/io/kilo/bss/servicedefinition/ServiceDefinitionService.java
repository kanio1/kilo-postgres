package io.kilo.bss.servicedefinition;

import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

/**
 * Serwis domenowy dla ServiceDefinition:
 * - pilnuje unikalności code
 * - obsługuje podstawowy CRUD
 */
@Service
@RequiredArgsConstructor
@Transactional
public class ServiceDefinitionService {

    private final ServiceDefinitionRepository repository;

    public ServiceDefinition create(String code, ServiceDefinition.Type type, String paramsJson) {
        if (code == null || code.isBlank()) {
            throw new ServiceDefinitionExceptions.ValidationException("ServiceDefinition code is required");
        }
        if (type == null) {
            throw new ServiceDefinitionExceptions.ValidationException("ServiceDefinition type is required");
        }
        if (repository.existsByCode(code)) {
            throw new ServiceDefinitionExceptions.DuplicateCodeException(code);
        }
        ServiceDefinition def = new ServiceDefinition(code, type, paramsJson);
        return repository.save(def);
    }

    public ServiceDefinition update(UUID id, ServiceDefinition.Type type, String paramsJson) {
        ServiceDefinition def = getById(id);
        def.update(type, paramsJson);
        return def;
    }

    public ServiceDefinition getById(UUID id) {
        return repository.findById(id)
                .orElseThrow(() -> new ServiceDefinitionExceptions.NotFoundException(id));
    }

    public List<ServiceDefinition> getAll() {
        return repository.findAll();
    }

    public void delete(UUID id) {
        if (!repository.existsById(id)) {
            throw new ServiceDefinitionExceptions.NotFoundException(id);
        }
        // W Sprint 1 nie mamy jeszcze Product/Subscription, więc brak walidacji powiązań.
        repository.deleteById(id);
    }
}