package io.kilo.bss.customer;

import io.kilo.bss.customer.Customer.AddressRole;
import io.kilo.bss.customeraddress.Address;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

/**
 * Customer service implementing business logic and validation.
 */
@Service
@RequiredArgsConstructor
@Transactional
public class CustomerService {

    private final CustomerRepository customerRepository;
    private final io.kilo.bss.customeraddress.AddressRepository addressRepository;

    public Customer create(CreateCustomerCommand cmd) {
        Customer customer = new Customer(cmd.type(), cmd.name());
        
        if (cmd.billingAddress() != null) {
            Address billing = addressRepository.save(cmd.billingAddress().toAddress());
            customer.setAddress(AddressRole.BILLING, billing);
        }
        if (cmd.serviceAddress() != null) {
            Address service = addressRepository.save(cmd.serviceAddress().toAddress());
            customer.setAddress(AddressRole.SERVICE, service);
        }
        return customerRepository.save(customer);
    }

    public Customer getById(UUID id) {
        return customerRepository.findById(id)
                .orElseThrow(() -> new CustomerExceptions.CustomerNotFoundException(id));
    }

    public List<Customer> getAll() {
        return customerRepository.findAll();
    }

    public Customer update(UUID id, UpdateCustomerCommand cmd) {
        Customer customer = getById(id);
        if (cmd.name() != null) {
            customer.rename(cmd.name());
        }
        if (cmd.billingAddress() != null) {
            Address billing = addressRepository.save(cmd.billingAddress().toAddress());
            customer.setAddress(AddressRole.BILLING, billing);
        } else if (cmd.billingAddress() == null && cmd.clearBillingAddress()) {
            customer.setAddress(AddressRole.BILLING, null);
        }
        if (cmd.serviceAddress() != null) {
            Address service = addressRepository.save(cmd.serviceAddress().toAddress());
            customer.setAddress(AddressRole.SERVICE, service);
        } else if (cmd.serviceAddress() == null && cmd.clearServiceAddress()) {
            customer.setAddress(AddressRole.SERVICE, null);
        }
        return customerRepository.save(customer);
    }

    public void delete(UUID id) {
        if (!customerRepository.existsById(id)) {
            throw new CustomerExceptions.CustomerNotFoundException(id);
        }
        customerRepository.deleteById(id);
    }

    // --- Command DTOs ---

    public record CreateCustomerCommand(
            Customer.Type type,
            String name,
            AddressDto billingAddress,
            AddressDto serviceAddress
    ) {
    }

    public record UpdateCustomerCommand(
            String name,
            AddressDto billingAddress,
            AddressDto serviceAddress,
            boolean clearBillingAddress,
            boolean clearServiceAddress
    ) {
    }

    // --- Value object for addresses ---

    public record AddressDto(
            String street,
            String city,
            String postalCode,
            String country,
            Double latitude,
            Double longitude
    ) {
        public Address toAddress() {
            return new Address(street, city, postalCode, country, latitude, longitude);
        }
    }
}