package io.kilo.bss.servicedefinition;

import jakarta.persistence.*;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.ToString;
import org.hibernate.annotations.GenericGenerator;

import java.util.UUID;

/**
 * Definicja elementarnej usługi (np. INTERNET_100M, IPTV_BASIC).
 */
@Entity
@Table(name = "service_definitions",
        indexes = {
                @Index(name = "ux_service_definitions_code", columnList = "code", unique = true)
        })
@Getter
@NoArgsConstructor
@ToString
@EqualsAndHashCode(of = "id")
public class ServiceDefinition {

    public enum Type {
        IPTV,
        INTERNET,
        TELEPHONY,
        VOIP
    }

    @Id
    @GeneratedValue(generator = "uuid2")
    @GenericGenerator(name = "uuid2", strategy = "org.hibernate.id.UUIDGenerator")
    @Column(name = "id", nullable = false, updatable = false, columnDefinition = "uuid")
    private UUID id;

    @Column(name = "code", nullable = false, unique = true, length = 64)
    private String code;

    @Enumerated(EnumType.STRING)
    @Column(name = "type", nullable = false, length = 32)
    private Type type;

    /**
     * Parametry usługi w formacie JSON (np. przepływność, limity).
     * W Sprint 1 jako prosty tekst JSON (walidacja biznesowa w kolejnych iteracjach).
     */
    @Column(name = "params_json", columnDefinition = "text")
    private String paramsJson;

    public ServiceDefinition(String code, Type type, String paramsJson) {
        this.code = code;
        this.type = type;
        this.paramsJson = paramsJson;
    }

    public void update(Type type, String paramsJson) {
        if (type != null) {
            this.type = type;
        }
        if (paramsJson != null) {
            this.paramsJson = paramsJson;
        }
    }
}