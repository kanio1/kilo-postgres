package io.kilo.bss.account;

import io.kilo.bss.accounttype.AccountType;
import jakarta.persistence.*;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.ToString;
import org.hibernate.annotations.GenericGenerator;

import java.time.OffsetDateTime;
import java.util.Map;
import java.util.UUID;

@Entity
@Table(name = "accounts",
        indexes = {
                @Index(name = "idx_accounts_external_id", columnList = "external_id", unique = true),
                @Index(name = "idx_accounts_status", columnList = "status")
        }
)
@Getter
@NoArgsConstructor
@ToString(exclude = "metadata")
@EqualsAndHashCode(of = "id")
public class Account {

    public enum Status {
        ACTIVE,
        SUSPENDED
    }

    @Id
    @GeneratedValue(generator = "uuid2")
    @GenericGenerator(name = "uuid2", strategy = "org.hibernate.id.UUIDGenerator")
    @Column(name = "id", nullable = false, updatable = false, columnDefinition = "uuid")
    private UUID id;

    /**
     * External identifier of Keycloak user (sub claim / user id).
     */
    @Column(name = "external_id", nullable = false, unique = true, length = 128)
    private String externalId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "account_type_id", nullable = false, columnDefinition = "uuid")
    private AccountType accountType;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 32)
    private Status status = Status.ACTIVE;

    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;

    @Column(name = "metadata_json", columnDefinition = "jsonb")
    @Convert(converter = AccountMetadataConverter.class)
    private Map<String, Object> metadata;

    @PrePersist
    void prePersist() {
        var now = OffsetDateTime.now();
        this.createdAt = now;
        this.updatedAt = now;
        if (this.status == null) {
            this.status = Status.ACTIVE;
        }
    }

    @PreUpdate
    void preUpdate() {
        this.updatedAt = OffsetDateTime.now();
    }

    public Account(String externalId, AccountType accountType, Map<String, Object> metadata) {
        this.externalId = externalId;
        this.accountType = accountType;
        this.status = Status.ACTIVE;
        this.metadata = metadata;
    }

    public void suspend() {
        this.status = Status.SUSPENDED;
    }

    public void activate() {
        this.status = Status.ACTIVE;
    }

    public void changeAccountType(AccountType newType) {
        this.accountType = newType;
    }

    public void updateMetadata(Map<String, Object> metadata) {
        this.metadata = metadata;
    }
}