package io.kilo.bss.coverage;

import io.kilo.bss.customeraddress.Address;
import jakarta.persistence.*;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.ToString;
import org.hibernate.annotations.GenericGenerator;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * CoverageNode reprezentuje obszar zasięgu usług (np. CITY / POP / NODE).
 * W SPRINT 1 służy do walidacji, czy adres klienta znajduje się w obsługiwanym obszarze.
 */
@Entity
@Table(name = "coverage_nodes")
@Getter
@NoArgsConstructor
@ToString(exclude = "addresses")
@EqualsAndHashCode(of = "id")
public class CoverageNode {

    public enum Type {
        CITY,
        POP,
        NODE
    }

    @Id
    @GeneratedValue(generator = "uuid2")
    @GenericGenerator(name = "uuid2", strategy = "org.hibernate.id.UUIDGenerator")
    @Column(name = "id", nullable = false, updatable = false, columnDefinition = "uuid")
    private UUID id;

    @Column(name = "name", nullable = false, length = 255)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(name = "type", nullable = false, length = 32)
    private Type type;

    /**
     * Opcjonalny opis obszaru (np. GEOJSON / kod strefy). W Sprint 1 traktowany jako prosty tekst.
     */
    @Column(name = "geo_area", length = 2000)
    private String geoArea;

    @ManyToMany
    @JoinTable(
            name = "coverage_node_addresses",
            joinColumns = @JoinColumn(name = "coverage_node_id", columnDefinition = "uuid"),
            inverseJoinColumns = @JoinColumn(name = "address_id", columnDefinition = "uuid")
    )
    private Set<Address> addresses = new HashSet<>();

    public CoverageNode(String name, Type type, String geoArea) {
        this.name = name;
        this.type = type;
        this.geoArea = geoArea;
    }

    public void update(String name, Type type, String geoArea) {
        if (name != null && !name.isBlank()) {
            this.name = name;
        }
        if (type != null) {
            this.type = type;
        }
        if (geoArea != null) {
            this.geoArea = geoArea;
        }
    }

    public void addAddress(Address address) {
        this.addresses.add(address);
    }

    public boolean covers(Address address) {
        return this.addresses.contains(address);
    }
}