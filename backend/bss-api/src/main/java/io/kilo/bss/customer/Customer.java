package io.kilo.bss.customer;

import io.kilo.bss.customeraddress.Address;
import jakarta.persistence.*;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.ToString;
import org.hibernate.annotations.GenericGenerator;

import java.util.Collections;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Entity
@Table(name = "customers")
@Getter
@NoArgsConstructor
@ToString
@EqualsAndHashCode(of = "id")
public class Customer {

    public enum Type {
        INDIVIDUAL,
        BUSINESS
    }

    public enum AddressRole {
        BILLING,
        SERVICE
    }

    @Id
    @GeneratedValue(generator = "uuid2")
    @GenericGenerator(name = "uuid2", strategy = "org.hibernate.id.UUIDGenerator")
    @Column(name = "id", nullable = false, updatable = false, columnDefinition = "uuid")
    private UUID id;

    @Enumerated(EnumType.STRING)
    @Column(name = "type", nullable = false, length = 32)
    private Type type;

    @Column(name = "name", nullable = false, length = 255)
    private String name;

    /**
     * Simple identifiers collection (e.g. NIP/PESEL/REGON, external CRM id).
     */
    @ElementCollection(fetch = FetchType.LAZY)
    @CollectionTable(
            name = "customer_identifiers",
            joinColumns = @JoinColumn(name = "customer_id", columnDefinition = "uuid")
    )
    @Column(name = "identifier", length = 128, nullable = false)
    @ToString.Exclude
    private Set<String> identifiers = new HashSet<>();

    @OneToMany(fetch = FetchType.LAZY, cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinTable(
            name = "customer_addresses_roles",
            joinColumns = @JoinColumn(name = "customer_id", columnDefinition = "uuid"),
            inverseJoinColumns = @JoinColumn(name = "address_id", columnDefinition = "uuid")
    )
    @MapKeyColumn(name = "role", length = 32)
    @ToString.Exclude
    private Map<AddressRole, Address> typedAddresses = new EnumMap<>(AddressRole.class);

    public Customer(Type type, String name) {
        this.type = type;
        this.name = name;
    }

    public void addAddress(Address address) {
        this.typedAddresses.put(AddressRole.BILLING, address);
    }

    public void setAddress(AddressRole role, Address address) {
        if (address == null) {
            this.typedAddresses.remove(role);
        } else {
            this.typedAddresses.put(role, address);
        }
    }

    public Address getBillingAddress() {
        return typedAddresses.get(AddressRole.BILLING);
    }

    public Address getServiceAddress() {
        return typedAddresses.get(AddressRole.SERVICE);
    }

    public Set<Address> getAddresses() {
        return new HashSet<>(typedAddresses.values());
    }

    public Map<AddressRole, Address> getTypedAddresses() {
        return Collections.unmodifiableMap(typedAddresses);
    }

    public void rename(String name) {
        this.name = name;
    }

    public void changeType(Type type) {
        this.type = type;
    }

    public String getName() {
        return name;
    }
}