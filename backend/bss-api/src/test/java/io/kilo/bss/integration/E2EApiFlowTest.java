package io.kilo.bss.integration;

import io.restassured.response.ValidatableResponse;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;
import java.util.UUID;

import static io.restassured.RestAssured.given;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * E2E API flow test demonstrating complete subscription lifecycle:
 * 1. Create ServiceDefinition
 * 2. Create Product
 * 3. Create PriceList
 * 4. Create Customer + Address
 * 5. Create CoverageNode
 * 6. Create Subscription
 */
class E2EApiFlowTest extends BaseIntegrationTest {

    @Test
    @DisplayName("Complete E2E flow: PriceList + Product + Customer + CoverageNode + Subscription")
    void e2eSubscriptionFlow() {
        // Step 1: Create ServiceDefinition
        UUID internetServiceId = createServiceDefinition("INTERNET_100M", "INTERNET", "{\"speed\":\"100M\"}");
        UUID iptvServiceId = createServiceDefinition("IPTV_BASIC", "IPTV", "{\"channels\":100}");

        // Step 2: Create Product composed of services
        UUID productId = createProduct("BUNDLE_100M", "Internet 100M + IPTV Basic", internetServiceId, iptvServiceId);

        // Step 3: Create PriceList with product pricing
        UUID priceListId = createPriceList("Standard 2025", LocalDate.of(2025, 1, 1), null);
        addPriceListItemForProduct(priceListId, productId, new BigDecimal("99.99"), "PLN");

        // Step 4: Create Customer with Address
        UUID customerId = createCustomer("INDIVIDUAL", "John Doe");
        UUID addressId = createAddress("Main Street 123", "Warsaw", "00-001", "Poland", 52.2297, 21.0122);
        assignAddressToCustomer(customerId, addressId, "SERVICE");

        // Step 5: Create CoverageNode
        UUID coverageNodeId = createCoverageNode("Warsaw Central", "CITY", "Warsaw area");
        addAddressToCoverageNode(coverageNodeId, addressId);

        // Step 6: Create Subscription
        UUID subscriptionId = createSubscription(customerId, productId, coverageNodeId, priceListId, LocalDate.of(2025, 2, 1));

        // Verify the subscription was created
        assertThat(subscriptionId).isNotNull();

        // Verify subscription can be activated
        activateSubscription(subscriptionId);
    }

    // Helper methods for API calls

    private UUID createServiceDefinition(String code, String type, String paramsJson) {
        Map<String, Object> body = Map.of(
                "code", code,
                "type", type,
                "paramsJson", paramsJson
        );

        return given()
                .spec(requestSpec().build())
                .auth().preemptive().basic("bss-admin", "admin") // In real tests, this would use Keycloak
                .body(body)
                .when()
                .post("/api/service-definitions")
                .then()
                .statusCode(201)
                .extract()
                .path("id");
    }

    private UUID createProduct(String code, String name, UUID... serviceDefinitionIds) {
        Map<String, Object> body = Map.of(
                "code", code,
                "name", name,
                "serviceDefinitionIds", serviceDefinitionIds
        );

        return given()
                .spec(requestSpec().build())
                .auth().preemptive().basic("bss-admin", "admin")
                .body(body)
                .when()
                .post("/api/products")
                .then()
                .statusCode(201)
                .extract()
                .path("id");
    }

    private UUID createPriceList(String name, LocalDate validFrom, LocalDate validTo) {
        Map<String, Object> body = Map.of(
                "name", name,
                "validFrom", validFrom.toString(),
                "validTo", validTo != null ? validTo.toString() : null
        );

        return given()
                .spec(requestSpec().build())
                .auth().preemptive().basic("bss-admin", "admin")
                .body(body)
                .when()
                .post("/api/price-lists")
                .then()
                .statusCode(201)
                .extract()
                .path("id");
    }

    private void addPriceListItemForProduct(UUID priceListId, UUID productId, BigDecimal price, String currency) {
        Map<String, Object> body = Map.of(
                "productId", productId.toString(),
                "price", price.toString(),
                "currency", currency
        );

        given()
                .spec(requestSpec().build())
                .auth().preemptive().basic("bss-admin", "admin")
                .body(body)
                .when()
                .post("/api/price-lists/{priceListId}/items", priceListId)
                .then()
                .statusCode(201);
    }

    private UUID createCustomer(String type, String name) {
        Map<String, Object> body = Map.of(
                "type", type,
                "name", name
        );

        return given()
                .spec(requestSpec().build())
                .auth().preemptive().basic("bss-admin", "admin")
                .body(body)
                .when()
                .post("/api/customers")
                .then()
                .statusCode(201)
                .extract()
                .path("id");
    }

    private UUID createAddress(String street, String city, String postalCode, String country, Double latitude, Double longitude) {
        Map<String, Object> body = Map.of(
                "street", street,
                "city", city,
                "postalCode", postalCode,
                "country", country,
                "latitude", latitude,
                "longitude", longitude
        );

        return given()
                .spec(requestSpec().build())
                .auth().preemptive().basic("bss-admin", "admin")
                .body(body)
                .when()
                .post("/api/addresses")
                .then()
                .statusCode(201)
                .extract()
                .path("id");
    }

    private void assignAddressToCustomer(UUID customerId, UUID addressId, String role) {
        Map<String, Object> body = Map.of(
                "addressId", addressId.toString(),
                "role", role
        );

        given()
                .spec(requestSpec().build())
                .auth().preemptive().basic("bss-admin", "admin")
                .body(body)
                .when()
                .post("/api/customers/{customerId}/addresses", customerId)
                .then()
                .statusCode(204);
    }

    private UUID createCoverageNode(String name, String type, String geoArea) {
        Map<String, Object> body = Map.of(
                "name", name,
                "type", type,
                "geoArea", geoArea
        );

        return given()
                .spec(requestSpec().build())
                .auth().preemptive().basic("bss-admin", "admin")
                .body(body)
                .when()
                .post("/api/coverage-nodes")
                .then()
                .statusCode(201)
                .extract()
                .path("id");
    }

    private void addAddressToCoverageNode(UUID coverageNodeId, UUID addressId) {
        given()
                .spec(requestSpec().build())
                .auth().preemptive().basic("bss-admin", "admin")
                .when()
                .post("/api/coverage-nodes/{coverageNodeId}/addresses/{addressId}", coverageNodeId, addressId)
                .then()
                .statusCode(204);
    }

    private UUID createSubscription(UUID customerId, UUID productId, UUID coverageNodeId, UUID priceListId, LocalDate startDate) {
        Map<String, Object> body = Map.of(
                "customerId", customerId.toString(),
                "productId", productId.toString(),
                "coverageNodeId", coverageNodeId.toString(),
                "priceListId", priceListId.toString(),
                "startDate", startDate.toString()
        );

        return given()
                .spec(requestSpec().build())
                .auth().preemptive().basic("bss-admin", "admin")
                .body(body)
                .when()
                .post("/api/subscriptions")
                .then()
                .statusCode(201)
                .extract()
                .path("id");
    }

    private void activateSubscription(UUID subscriptionId) {
        given()
                .spec(requestSpec().build())
                .auth().preemptive().basic("bss-admin", "admin")
                .when()
                .post("/api/subscriptions/{subscriptionId}/activate", subscriptionId)
                .then()
                .statusCode(200);
    }
}