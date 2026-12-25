package com.digicheese.digi_v2.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.DynamicTest.dynamicTest;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.anonymous;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;

import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

// The rights of every address of the API. An address missing here fails the test: its rights have to be decided.
@IntegrationTest
@Transactional
class ApiRightsIntegrationTest {

    private static final List<String> ROLES = List.of("ADMIN", "OP_COLIS", "OP_STOCK");
    private static final List<String> ADMIN = List.of("ADMIN");
    private static final List<String> PARCEL = List.of("ADMIN", "OP_COLIS");
    private static final List<String> STOCK = List.of("ADMIN", "OP_STOCK");

    // The validation comes before the rights: these bodies have to be valid
    private static final String ITEM = """
            {"name": "x", "weightGrams": 1, "lengthMm": 1, "widthMm": 1, "heightMm": 1, "points": 1, "valueCents": 1}
            """;
    private static final String ORDER = """
            {"customerId": -1, "addressId": -1, "lines": [{"itemId": -1, "quantity": 1}]}
            """;
    private static final String CUSTOMER = """
            {"lastname": "x", "firstname": "x", "addresses": [{"streetNumber": "1", "streetName": "x", "townId": -1}]}
            """;
    private static final String TOWN = "{\"name\": \"x\", \"postalCode\": \"44000\"}";
    private static final String FEE = "{\"label\": \"x\", \"maxWeightGrams\": 1, \"priceCents\": 1}";
    private static final String USER = """
            {"firstname": "x", "lastname": "x", "email": "x@example.com", "password": "Secret-1", "roles": ["ADMIN"]}
            """;
    private static final String PERIOD = "?start=2026-01-01&end=2026-01-31";

    private static final List<Endpoint> ENDPOINTS = List.of(
            new Endpoint("GET", "/utilisateurs", ADMIN),
            new Endpoint("GET", "/utilisateurs/{id}", ADMIN),
            new Endpoint("GET", "/utilisateurs/par-email", "?email=x@example.com", ADMIN),
            new Endpoint("POST", "/utilisateurs", "", USER, ADMIN),
            new Endpoint("PATCH", "/utilisateurs/{id}", ADMIN),
            new Endpoint("DELETE", "/utilisateurs/{id}", ADMIN),
            new Endpoint("GET", "/roles", ADMIN),
            new Endpoint("GET", "/roles/{id}", ADMIN),
            new Endpoint("GET", "/roles/par-libelle", "?roleLabel=x", ADMIN),
            new Endpoint("POST", "/roles", "", "{\"roleLabel\": \"X\"}", ADMIN),
            new Endpoint("PATCH", "/roles/{id}", ADMIN),
            new Endpoint("DELETE", "/roles/{id}", ADMIN),
            new Endpoint("GET", "/articles", ROLES),
            new Endpoint("GET", "/articles/{id}", ROLES),
            new Endpoint("POST", "/articles", "", ITEM, ADMIN),
            new Endpoint("PUT", "/articles/{id}", "", ITEM, ADMIN),
            new Endpoint("DELETE", "/articles/{id}", ADMIN),
            new Endpoint("GET", "/emballages", PARCEL),
            new Endpoint("GET", "/emballages/{id}", PARCEL),
            new Endpoint("POST", "/emballages", "", ITEM, ADMIN),
            new Endpoint("PUT", "/emballages/{id}", "", ITEM, ADMIN),
            new Endpoint("DELETE", "/emballages/{id}", ADMIN),
            new Endpoint("GET", "/communes", PARCEL),
            new Endpoint("GET", "/communes/{id}", PARCEL),
            new Endpoint("POST", "/communes", "", TOWN, ADMIN),
            new Endpoint("PUT", "/communes/{id}", "", TOWN, ADMIN),
            new Endpoint("DELETE", "/communes/{id}", ADMIN),
            new Endpoint("GET", "/frais-envoi", PARCEL),
            new Endpoint("GET", "/frais-envoi/{id}", PARCEL),
            new Endpoint("GET", "/frais-envoi/applicable", "?weightGrams=1", PARCEL),
            new Endpoint("POST", "/frais-envoi", "", FEE, ADMIN),
            new Endpoint("PUT", "/frais-envoi/{id}", "", FEE, ADMIN),
            new Endpoint("DELETE", "/frais-envoi/{id}", ADMIN),
            new Endpoint("GET", "/parametres", ADMIN),
            new Endpoint("PUT", "/parametres/{code}", "", "{\"value\": 1}", ADMIN),
            new Endpoint("GET", "/indicateurs/activite", PERIOD, ADMIN),
            new Endpoint("GET", "/indicateurs/etat-actuel", ADMIN),
            new Endpoint("GET", "/clients", PARCEL),
            new Endpoint("GET", "/clients/{id}", PARCEL),
            new Endpoint("GET", "/clients/{id}/historique", PARCEL),
            new Endpoint("POST", "/clients", "", CUSTOMER, PARCEL),
            new Endpoint("PUT", "/clients/{id}", "", CUSTOMER, PARCEL),
            new Endpoint("DELETE", "/clients/{id}", PARCEL),
            new Endpoint("GET", "/commandes", PARCEL),
            new Endpoint("GET", "/commandes/{id}", PARCEL),
            new Endpoint("GET", "/commandes/{id}/historique", PARCEL),
            new Endpoint("POST", "/commandes", "", ORDER, PARCEL),
            new Endpoint("PUT", "/commandes/{id}", "", ORDER, PARCEL),
            new Endpoint("POST", "/commandes/{id}/expedition", PARCEL),
            new Endpoint("PUT", "/commandes/{id}/suivi", "", "{\"trackingNumber\": \"x\"}", PARCEL),
            new Endpoint("GET", "/commandes/{id}/conditionnement", PARCEL),
            new Endpoint("POST", "/commandes/{id}/conditionnement", "", "{\"packagingId\": -1}", PARCEL),
            new Endpoint("GET", "/commandes/{id}/communications/{type}", PARCEL),
            new Endpoint("POST", "/commandes/{id}/communications/{type}/envoi", PARCEL),
            new Endpoint("GET", "/commandes/{id}/communications/{type}/courrier.pdf", PARCEL),
            new Endpoint("GET", "/commandes/{id}/bon-de-preparation.pdf", PARCEL),
            new Endpoint("GET", "/statistiques/colis", PERIOD, PARCEL),
            new Endpoint("GET", "/stocks", ROLES),
            new Endpoint("GET", "/stocks/{id}", ROLES),
            new Endpoint("GET", "/stocks/{id}/mouvements", STOCK),
            new Endpoint(
                    "PUT",
                    "/stocks/{id}/quantite",
                    "",
                    "{\"expectedQuantity\": 1, \"quantity\": 2, \"reason\": \"RECEPTION\"}",
                    STOCK),
            new Endpoint("GET", "/inventaires", STOCK),
            new Endpoint("GET", "/inventaires/{id}", STOCK),
            new Endpoint(
                    "POST",
                    "/inventaires",
                    "",
                    "{\"lines\": [{\"itemId\": -1, \"expectedQuantity\": 1, \"countedQuantity\": 1}]}",
                    STOCK),
            new Endpoint("GET", "/documents/etat-des-stocks.pdf", STOCK),
            new Endpoint("GET", "/documents/etat-des-stocks.csv", STOCK),
            new Endpoint("GET", "/documents/feuille-de-comptage.pdf", STOCK),
            new Endpoint("GET", "/documents/inventaires/{id}", STOCK),
            new Endpoint("GET", "/reapprovisionnement", STOCK),
            new Endpoint("GET", "/reapprovisionnement/message.txt", STOCK),
            new Endpoint("POST", "/reapprovisionnement/envoi", "", "{\"recipient\": \"x@example.com\"}", STOCK));

    // Open without a role: their access is covered by SecurityIntegrationTest
    private static final List<String> AUTHENTICATION = List.of("POST /auth/login", "POST /auth/logout", "GET /auth/me");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private RequestMappingHandlerMapping requestMappingHandlerMapping;

    @Test
    void coversEveryAddress() {
        List<String> addresses = requestMappingHandlerMapping.getHandlerMethods().entrySet().stream()
                .filter(entry -> entry.getValue().getBeanType().getPackageName().startsWith("com.digicheese"))
                .map(entry -> entry.getKey()
                                .getMethodsCondition()
                                .getMethods()
                                .iterator()
                                .next() + " "
                        + entry.getKey().getPatternValues().iterator().next())
                .toList();

        assertThat(Stream.concat(ENDPOINTS.stream().map(Endpoint::toString), AUTHENTICATION.stream()))
                .containsExactlyInAnyOrderElementsOf(addresses);
    }

    @TestFactory
    Stream<DynamicTest> appliesTheRightsOfEveryAddress() {
        return ENDPOINTS.stream()
                .map(endpoint -> dynamicTest(endpoint.toString(), () -> {
                    assertThat(status(endpoint, anonymous()))
                            .as("without login")
                            .isEqualTo(401);
                    for (String role : ROLES) {
                        int status = status(endpoint, user("someone").roles(role));
                        if (endpoint.roles().contains(role)) {
                            assertThat(status).as(role).isNotIn(401, 403, 500);
                        } else {
                            assertThat(status).as(role).isEqualTo(403);
                        }
                    }
                }));
    }

    private int status(Endpoint endpoint, RequestPostProcessor user) throws Exception {
        String address = endpoint.pattern()
                .replace("{id}", "-1")
                .replace("{type}", "confirmation")
                .replace("{code}", "INCONNU");
        return mockMvc.perform(request(HttpMethod.valueOf(endpoint.method()), address + endpoint.query())
                        .with(user)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(endpoint.body()))
                .andReturn()
                .getResponse()
                .getStatus();
    }

    private record Endpoint(String method, String pattern, String query, String body, List<String> roles) {

        Endpoint(String method, String pattern, String query, List<String> roles) {
            this(method, pattern, query, "{}", roles);
        }

        Endpoint(String method, String pattern, List<String> roles) {
            this(method, pattern, "", roles);
        }

        @Override
        public String toString() {
            return method + " " + pattern;
        }
    }
}
