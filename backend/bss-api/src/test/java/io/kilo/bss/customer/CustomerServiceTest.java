package io.kilo.bss.customer;

import io.kilo.bss.customer.Customer.Type;
import io.kilo.bss.customeraddress.Address;
import io.kilo.bss.customeraddress.AddressRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentMatchers;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

/**
 * Unit tests for CustomerService focusing on domain rules:
 * - create with billing/service addresses
 * - update with address changes
 * - delete and not found scenarios
 */
class CustomerServiceTest {

    private final CustomerRepository customerRepository = mock(CustomerRepository.class);
    private final AddressRepository addressRepository = mock(AddressRepository.class);
    private final CustomerService service = new CustomerService(customerRepository, addressRepository);

    @Nested
    class CreateCustomerTests {

        @Test
        @DisplayName("should create individual customer with minimal data")
        void shouldCreateMinimalIndividualCustomer() {
            var cmd = new CustomerService.CreateCustomerCommand(
                    Type.INDIVIDUAL, "John Doe", null, null
            );
            Customer saved = new Customer(Type.INDIVIDUAL, "John Doe");
            setId(saved, UUID.randomUUID());
            when(customerRepository.save(ArgumentMatchers.any(Customer.class)))
                    .thenReturn(saved);

            Customer result = service.create(cmd);

            assertThat(result.getType()).isEqualTo(Type.INDIVIDUAL);
            assertThat(result.getName()).isEqualTo("John Doe");
            verify(customerRepository).save(ArgumentMatchers.any(Customer.class));
            verify(addressRepository, never()).save(ArgumentMatchers.any());
        }

        @Test
        @DisplayName("should create business customer with addresses and save them")
        void shouldCreateBusinessCustomerWithAddresses() {
            var billingDto = new CustomerService.AddressDto("123 Main St", "Warsaw", "00-001", "PL", 52.2297, 21.0122);
            var serviceDto = new CustomerService.AddressDto("456 Oak Ave", "Krakow", "30-001", "PL", 50.0647, 19.9450);

            var cmd = new CustomerService.CreateCustomerCommand(
                    Type.BUSINESS, "ACME Corp", billingDto, serviceDto
            );

            Address billing = billingDto.toAddress();
            Address serviceAddr = serviceDto.toAddress();
            Customer savedCustomer = new Customer(Type.BUSINESS, "ACME Corp");
            setId(savedCustomer, UUID.randomUUID());

            when(addressRepository.save(billing)).thenReturn(billing);
            when(addressRepository.save(serviceAddr)).thenReturn(serviceAddr);
            when(customerRepository.save(ArgumentMatchers.any(Customer.class)))
                    .thenReturn(savedCustomer);

            Customer result = service.create(cmd);

            assertThat(result.getType()).isEqualTo(Type.BUSINESS);
            assertThat(result.getName()).isEqualTo("ACME Corp");
            verify(addressRepository, times(2)).save(ArgumentMatchers.any(Address.class));
            verify(customerRepository).save(ArgumentMatchers.any(Customer.class));
        }
    }

    @Nested
    class UpdateCustomerTests {

        @Test
        @DisplayName("should update customer name")
        void shouldUpdateCustomer() {
            UUID id = UUID.randomUUID();
            Customer existing = new Customer(Type.INDIVIDUAL, "Old Name");
            setId(existing, id);
            when(customerRepository.findById(id)).thenReturn(Optional.of(existing));

            Customer saved = new Customer(Type.INDIVIDUAL, "New Name");
            setId(saved, id);
            when(customerRepository.save(ArgumentMatchers.any(Customer.class))).thenReturn(saved);

            var cmd = new CustomerService.UpdateCustomerCommand(
                    "New Name", null, null, false, false
            );

            Customer result = service.update(id, cmd);

            assertThat(result.getName()).isEqualTo("New Name");
            verify(customerRepository).findById(id);
            verify(customerRepository).save(existing);
        }

        @Test
        @DisplayName("should throw when customer not found")
        void shouldThrowWhenNotFound() {
            UUID id = UUID.randomUUID();
            when(customerRepository.findById(id)).thenReturn(Optional.empty());

            var cmd = new CustomerService.UpdateCustomerCommand("Name", null, null, false, false);

            assertThatThrownBy(() -> service.update(id, cmd))
                    .isInstanceOf(CustomerExceptions.CustomerNotFoundException.class);
        }
    }

    @Nested
    class DeleteAndGetTests {

        @Test
        @DisplayName("should delete existing customer")
        void shouldDeleteExistingCustomer() {
            UUID id = UUID.randomUUID();
            when(customerRepository.existsById(id)).thenReturn(true);

            service.delete(id);

            verify(customerRepository).deleteById(id);
        }

        @Test
        @DisplayName("should throw when deleting non-existing customer")
        void shouldThrowWhenDeletingNonExisting() {
            UUID id = UUID.randomUUID();
            when(customerRepository.existsById(id)).thenReturn(false);

            assertThatThrownBy(() -> service.delete(id))
                    .isInstanceOf(CustomerExceptions.CustomerNotFoundException.class);
        }

        @Test
        @DisplayName("should get customer by id")
        void shouldGetById() {
            UUID id = UUID.randomUUID();
            Customer customer = new Customer(Type.INDIVIDUAL, "Test");
            setId(customer, id);
            when(customerRepository.findById(id)).thenReturn(Optional.of(customer));

            Customer result = service.getById(id);

            assertThat(result).isSameAs(customer);
        }

        @Test
        @DisplayName("should throw when customer not found by id")
        void shouldThrowWhenNotFoundById() {
            UUID id = UUID.randomUUID();
            when(customerRepository.findById(id)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.getById(id))
                    .isInstanceOf(CustomerExceptions.CustomerNotFoundException.class);
        }

        @Test
        @DisplayName("should return all customers")
        void shouldGetAll() {
            Customer c1 = new Customer(Type.INDIVIDUAL, "A");
            Customer c2 = new Customer(Type.BUSINESS, "B");
            when(customerRepository.findAll()).thenReturn(java.util.List.of(c1, c2));

            var result = service.getAll();

            assertThat(result).hasSize(2);
        }
    }

    private void setId(Customer customer, UUID id) {
        try {
            var field = Customer.class.getDeclaredField("id");
            field.setAccessible(true);
            field.set(customer, id);
        } catch (Exception ignored) {}
    }
}