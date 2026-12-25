package com.digicheese.digi_v2.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.digicheese.digi_v2.models.Town;
import com.digicheese.digi_v2.repositories.AddressRepository;
import com.digicheese.digi_v2.repositories.TownRepository;
import com.jayway.jsonpath.JsonPath;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

@IntegrationTest
@Transactional
@WithMockUser(username = "anna@example.com", roles = "OP_COLIS")
class CustomerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private TownRepository townRepository;

    @Autowired
    private AddressRepository addressRepository;

    @Autowired
    private EntityManager entityManager;

    private int townId;

    @BeforeEach
    void createTown() {
        townId = townRepository.save(new Town("Bourg-en-Bresse", "01000")).getId();
    }

    @Test
    void keepsTheHistoryOfACustomerWithoutItsPersonalData() throws Exception {
        String created = create("Durand", "Alix", "famille@example.com");
        int id = JsonPath.read(created, "$.id");
        int addressId = JsonPath.read(created, "$.addresses[0].id");
        reload();

        send(HttpMethod.PUT, "/clients/" + id, """
                {"lastname": "Durand", "firstname": "Alix", "email": "new@example.com", "addresses": [
                 {"id": %d, "streetNumber": "2", "streetName": "rue des Lilas", "townId": %d},
                 {"streetNumber": "3", "streetName": "rue des Roses", "townId": %d}]}
                """.formatted(addressId, townId, townId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.addresses[0].id").value(addressId))
                .andExpect(jsonPath("$.addresses[1].id").isNumber())
                .andExpect(jsonPath("$.addresses[1].postalCode").value("01000"))
                .andExpect(jsonPath("$.updatedBy").value("anna@example.com"));
        reload();

        mockMvc.perform(get("/clients/" + id))
                .andExpect(jsonPath("$.addresses.length()").value(2));
        mockMvc.perform(get("/clients/" + id + "/historique"))
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].action").value("UPDATED"))
                .andExpect(jsonPath("$[0].author").value("anna@example.com"))
                .andExpect(jsonPath("$[0].createdAt").isNotEmpty())
                .andExpect(jsonPath("$[0].detail").value("Champs modifiés : email, adresse, adresse ajoutée"))
                .andExpect(jsonPath("$[1].detail").value("Fiche client créée"));
    }

    @Test
    void removesAnAddressAndMarksTheCustomerAsModified() throws Exception {
        int id = JsonPath.read(create("Durand", "Alix", null), "$.id");
        reload();

        send(HttpMethod.PUT, "/clients/" + id, customer("Durand", "Alix", null)).andExpect(status().isOk());
        reload();

        assertThat(addressRepository.count()).isEqualTo(1);
        mockMvc.perform(get("/clients/" + id + "/historique"))
                .andExpect(jsonPath("$[0].detail").value("Champs modifiés : adresse supprimée, adresse ajoutée"));
    }

    @Test
    void searchesSortsAndPaginates() throws Exception {
        create("Durand", "Alix", "famille@example.com");
        create("Durand", "Zoé", "famille@example.com");
        create("Petit", "Jeanne", null);

        search("search", "DURAND").andExpect(jsonPath("$.totalElements").value(2));
        search("search", "jean").andExpect(jsonPath("$.totalElements").value(1));
        search("search", "famille@").andExpect(jsonPath("$.totalElements").value(2));
        search("search", "").andExpect(jsonPath("$.totalElements").value(3));
        search("sort", "FIRSTNAME", "direction", "DESC", "size", "1")
                .andExpect(jsonPath("$.content[0].firstname").value("Zoé"))
                .andExpect(jsonPath("$.totalPages").value(3));
        search("sort", "PHONE").andExpect(status().isBadRequest());
    }

    @Test
    void deletesACustomerWithItsAddressesThenTheTown() throws Exception {
        int id = JsonPath.read(create("Durand", "Alix", null), "$.id");
        reload();

        deleteTown().andExpect(status().isConflict());
        send(HttpMethod.DELETE, "/clients/" + id, "").andExpect(status().isNoContent());
        reload();

        assertThat(addressRepository.count()).isZero();
        send(HttpMethod.GET, "/clients/" + id, "").andExpect(status().isNotFound());
        deleteTown().andExpect(status().isNoContent());
    }

    @Test
    void refusesAnUnknownTown() throws Exception {
        townId = -1;

        send(HttpMethod.POST, "/clients", customer("Durand", "Alix", null))
                .andExpect(status().isUnprocessableContent());
    }

    private ResultActions deleteTown() throws Exception {
        return mockMvc.perform(request(HttpMethod.DELETE, "/communes/" + townId)
                .with(user("admin@example.com").roles("ADMIN")));
    }

    private ResultActions search(String... parameters) throws Exception {
        MockHttpServletRequestBuilder search = get("/clients");
        for (int i = 0; i < parameters.length; i += 2) {
            search.param(parameters[i], parameters[i + 1]);
        }
        return mockMvc.perform(search);
    }

    private String create(String lastname, String firstname, String email) throws Exception {
        return send(HttpMethod.POST, "/clients", customer(lastname, firstname, email))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();
    }

    private String customer(String lastname, String firstname, String email) {
        return """
                {"lastname": "%s", "firstname": "%s", "email": %s,
                 "addresses": [{"streetNumber": "1 bis", "streetName": "rue des Lilas", "townId": %d}]}
                """.formatted(lastname, firstname, email == null ? null : "\"" + email + "\"", townId);
    }

    private void reload() {
        entityManager.flush();
        entityManager.clear();
    }

    private ResultActions send(HttpMethod method, String path, String body) throws Exception {
        return mockMvc.perform(
                request(method, path).contentType(MediaType.APPLICATION_JSON).content(body));
    }
}
