package io.kilo.bss.customer;

import io.kilo.bss.customer.Customer.Type;
import io.kilo.bss.customeraddress.Address;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

/**
 * REST API for Customer and Address management.
 * - CRUD for customers
 * - Assign billing/service addresses
 */
@RestController
@RequestMapping("/api/customers")
@RequiredArgsConstructor
@Validated
public class CustomerController {

    private final CustomerService customerService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('BSS_ADMIN','BSS_OPERATOR')")
    public CustomerResponse create(@Valid @RequestBody CreateCustomerRequest request) {
        var cmd = new CustomerService.CreateCustomerCommand(
                request.type(),
                request.name(),
                request.billingAddress() != null ? request.billingAddress().toAddressDto() : null,
                request.serviceAddress() != null ? request.serviceAddress().toAddressDto() : null
        );
        return CustomerResponse.from(customerService.create(cmd));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('BSS_ADMIN','BSS_OPERATOR','SERVICE_PROVIDER','NETWORK_OPERATOR')")
    public CustomerResponse getById(@PathVariable UUID id) {
        return CustomerResponse.from(customerService.getById(id));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('BSS_ADMIN','BSS_OPERATOR')")
    public List<CustomerResponse> list() {
        return customerService.getAll().stream()
                .map(CustomerResponse::from)
                .toList();
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('BSS_ADMIN','BSS_OPERATOR')")
    public CustomerResponse update(@PathVariable UUID id,
                                   @Valid @RequestBody UpdateCustomerRequest request) {
        var cmd = new CustomerService.UpdateCustomerCommand(
                request.name(),
                request.billingAddress() != null ? request.billingAddress().toAddressDto() : null,
                request.serviceAddress() != null ? request.serviceAddress().toAddressDto() : null,
                request.clearBillingAddress(),
                request.clearServiceAddress()
        );
        return CustomerResponse.from(customerService.update(id, cmd));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('BSS_ADMIN')")
    public void delete(@PathVariable UUID id) {
        customerService.delete(id);
    }

    // DTOs

    public record AddressRequest(
            @NotBlank String street,
            @NotBlank String city,
            @NotBlank String postalCode,
            @NotBlank String country,
            Double latitude,
            Double longitude
    ) {
        CustomerService.AddressDto toAddressDto() {
            return new CustomerService.AddressDto(
                    street,
                    city,
                    postalCode,
                    country,
                    latitude,
                    longitude
            );
        }
    }

    public record CreateCustomerRequest(
            @NotNull Type type,
            @NotBlank String name,
            AddressRequest billingAddress,
            AddressRequest serviceAddress
    ) {
    }

    public record UpdateCustomerRequest(
            String name,
            AddressRequest billingAddress,
            AddressRequest serviceAddress,
            boolean clearBillingAddress,
            boolean clearServiceAddress
    ) {
    }

    public record CustomerResponse(
            UUID id,
            Type type,
            String name,
            AddressView billingAddress,
            AddressView serviceAddress
    ) {
        public static CustomerResponse from(Customer customer) {
            return new CustomerResponse(
                    customer.getId(),
                    customer.getType(),
                    customer.getName(),
                    AddressView.from(customer.getBillingAddress()),
                    AddressView.from(customer.getServiceAddress())
            );
        }
    }

    public record AddressView(
            UUID id,
            String street,
            String city,
            String postalCode,
            String country,
            Double latitude,
            Double longitude
    ) {
        public static AddressView from(Address address) {
            if (address == null) {
                return null;
            }
            return new AddressView(
                    address.getId(),
                    address.getStreet(),
                    address.getCity(),
                    address.getPostalCode(),
                    address.getCountry(),
                    address.getLatitude(),
                    address.getLongitude()
            );
        }
    }
}