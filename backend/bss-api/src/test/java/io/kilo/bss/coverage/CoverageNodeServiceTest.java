package io.kilo.bss.coverage;

import io.kilo.bss.customer.Customer;
import io.kilo.bss.customer.CustomerRepository;
import io.kilo.bss.customer.Customer.Type;
import io.kilo.bss.customeraddress.Address;
import io.kilo.bss.customeraddress.AddressRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static io.kilo.bss.coverage.CoverageNodeExceptions.NotFoundException;
import static io.kilo.bss.coverage.CoverageNodeExceptions.ValidationException;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

/**
 * Unit tests for CoverageNodeService.
 * Assumes CoverageNodeService API:
 * - create(name, type, geoArea)
 * - update(id, name, type, geoArea)
 * - getById(id)
 * - getAll()
 * - delete(id)
 * - addAddress(nodeId, addressId)
 * - isCustomerCovered(nodeId, customerId)
 */
class CoverageNodeServiceTest {

    private final CoverageNodeRepository coverageNodeRepository = mock(CoverageNodeRepository.class);
    private final AddressRepository addressRepository = mock(AddressRepository.class);
    private final CustomerRepository customerRepository = mock(CustomerRepository.class);

    private final CoverageNodeService service =
            new CoverageNodeService(coverageNodeRepository, addressRepository, customerRepository);

    @Test
    @DisplayName("create() should persist valid CoverageNode")
    void create_persistsNode() {
        when(coverageNodeRepository.save(any(CoverageNode.class)))
                .thenAnswer(invocation -> {
                    CoverageNode n = invocation.getArgument(0);
                    try {
                        var f = CoverageNode.class.getDeclaredField("id");
                        f.setAccessible(true);
                        f.set(n, UUID.randomUUID());
                    } catch (Exception ignored) {
                    }
                    return n;
                });

        CoverageNode node = service.create("Node-1", CoverageNode.Type.CITY, "Area-1");

        assertThat(node.getId()).isNotNull();
        assertThat(node.getName()).isEqualTo("Node-1");
        assertThat(node.getType()).isEqualTo(CoverageNode.Type.CITY);
        verify(coverageNodeRepository).save(any(CoverageNode.class));
    }

    @Test
    @DisplayName("create() should fail on blank name")
    void create_blankName_fails() {
        assertThatThrownBy(() -> service.create("  ", CoverageNode.Type.CITY, "X"))
                .isInstanceOf(ValidationException.class);
    }

    @Test
    @DisplayName("getById() should throw when not found")
    void getById_notFound() {
        UUID id = UUID.randomUUID();
        when(coverageNodeRepository.findById(id)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getById(id))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    @DisplayName("addAddress() attaches address to coverage node")
    void addAddress_attaches() {
        UUID nodeId = UUID.randomUUID();
        UUID addressId = UUID.randomUUID();

        CoverageNode node = new CoverageNode("N", CoverageNode.Type.NODE, "G");
        Address address = new Address("S", "C", "00-000", "PL", null, null);

        when(coverageNodeRepository.findById(nodeId)).thenReturn(Optional.of(node));
        when(addressRepository.findById(addressId)).thenReturn(Optional.of(address));

        service.addAddress(nodeId, addressId);

        assertThat(node.getAddresses()).contains(address);
    }

    @Test
    @DisplayName("isCustomerCovered() true when any customer address in node addresses")
    void isCustomerCovered_true() {
        UUID nodeId = UUID.randomUUID();
        UUID customerId = UUID.randomUUID();

        CoverageNode node = new CoverageNode("N", CoverageNode.Type.NODE, "G");
        Address address = new Address("S", "C", "00-000", "PL", null, null);
        node.getAddresses().add(address);

        Customer customer = new Customer(Type.INDIVIDUAL, "John");
        customer.addAddress(address);

        when(coverageNodeRepository.findById(nodeId)).thenReturn(Optional.of(node));
        when(customerRepository.findById(customerId)).thenReturn(Optional.of(customer));

        boolean covered = service.isCustomerCovered(nodeId, customerId);

        assertThat(covered).isTrue();
    }

    @Test
    @DisplayName("isCustomerCovered() false when no matching address")
    void isCustomerCovered_false() {
        UUID nodeId = UUID.randomUUID();
        UUID customerId = UUID.randomUUID();

        CoverageNode node = new CoverageNode("N", CoverageNode.Type.NODE, "G");
        Address nodeAddress = new Address("A", "X", "00-000", "PL", null, null);
        node.getAddresses().add(nodeAddress);

        Customer customer = new Customer(Type.INDIVIDUAL, "John");
        // brak adresów pokrywających się z node.addresses => oczekujemy false

        when(coverageNodeRepository.findById(nodeId)).thenReturn(Optional.of(node));
        when(customerRepository.findById(customerId)).thenReturn(Optional.of(customer));

        boolean covered = service.isCustomerCovered(nodeId, customerId);

        assertThat(covered).isFalse();
    }
}