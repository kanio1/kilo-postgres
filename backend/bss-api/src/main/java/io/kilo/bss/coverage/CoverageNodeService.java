package io.kilo.bss.coverage;

import io.kilo.bss.customer.Customer;
import io.kilo.bss.customer.CustomerRepository;
import io.kilo.bss.customeraddress.Address;
import io.kilo.bss.customeraddress.AddressRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

/**
 * Serwis domenowy dla CoverageNode:
 * - zarządzanie węzłami zasięgu
 * - powiązanie z Address
 * - walidacja, czy adres/klient znajduje się w zasięgu
 */
@Service
@RequiredArgsConstructor
@Transactional
public class CoverageNodeService {

    private final CoverageNodeRepository coverageNodeRepository;
    private final AddressRepository addressRepository;
    private final CustomerRepository customerRepository;

    public CoverageNode create(String name, CoverageNode.Type type, String geoArea) {
        if (name == null || name.isBlank()) {
            throw new CoverageNodeExceptions.ValidationException("CoverageNode name is required");
        }
        if (type == null) {
            throw new CoverageNodeExceptions.ValidationException("CoverageNode type is required");
        }
        CoverageNode node = new CoverageNode(name, type, geoArea);
        return coverageNodeRepository.save(node);
    }

    public CoverageNode update(UUID id, String name, CoverageNode.Type type, String geoArea) {
        CoverageNode node = getById(id);
        node.update(name, type, geoArea);
        return node;
    }

    public CoverageNode getById(UUID id) {
        return coverageNodeRepository.findById(id)
                .orElseThrow(() -> new CoverageNodeExceptions.NotFoundException(id));
    }

    public List<CoverageNode> searchByName(String name) {
        if (name == null || name.isBlank()) {
            return coverageNodeRepository.findAll();
        }
        return coverageNodeRepository.findByNameContainingIgnoreCase(name);
    }

    public void delete(UUID id) {
        if (!coverageNodeRepository.existsById(id)) {
            throw new CoverageNodeExceptions.NotFoundException(id);
        }
        coverageNodeRepository.deleteById(id);
    }

    public CoverageNode addAddress(UUID coverageNodeId, UUID addressId) {
        CoverageNode node = getById(coverageNodeId);
        Address address = addressRepository.findById(addressId)
                .orElseThrow(() -> new CoverageNodeExceptions.AddressNotFoundException(addressId));
        node.addAddress(address);
        return node;
    }

    /**
     * Sprawdza, czy adres klienta znajduje się w zasięgu danego CoverageNode.
     * W Sprint 1 zakładamy prosty model:
     * - jeżeli którykolwiek z adresów klienta jest przypisany do CoverageNode, uznajemy, że klient jest w zasięgu.
     */
    public boolean isCustomerCovered(UUID coverageNodeId, UUID customerId) {
        CoverageNode node = getById(coverageNodeId);
        Customer customer = customerRepository.findById(customerId)
                .orElseThrow(() -> new CoverageNodeExceptions.CustomerNotFoundException(customerId));

        // Uproszczenie: sprawdzamy, czy którykolwiek adres klienta jest w kolekcji node.addresses
        return customer.getAddresses().stream().anyMatch(node::covers);
    }
}