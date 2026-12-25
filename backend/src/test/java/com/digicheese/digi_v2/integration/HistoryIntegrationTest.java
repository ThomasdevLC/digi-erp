package com.digicheese.digi_v2.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.digicheese.digi_v2.dtos.HistoryEntryDTO;
import com.digicheese.digi_v2.models.HistoryAction;
import com.digicheese.digi_v2.models.HistoryType;
import com.digicheese.digi_v2.services.IHistoryService;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.IllegalTransactionStateException;
import org.springframework.transaction.annotation.Transactional;

@IntegrationTest
@WithMockUser(username = "admin@example.com", roles = "ADMIN")
class HistoryIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private IHistoryService historyService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void isOnlyWrittenInTheTransactionOfAnAction() {
        assertThatThrownBy(() -> historyService.record(HistoryType.ITEM, 1, HistoryAction.CREATED, "Article"))
                .isInstanceOf(IllegalTransactionStateException.class);
    }

    @Test
    @Transactional
    void followsAccountsWithoutTheirPassword() throws Exception {
        String created = send(HttpMethod.POST, "/utilisateurs", """
                {"firstname": "Eve", "lastname": "Test", "email": "eve@example.com", "password": "Secret-1",
                 "roles": ["OP_COLIS"]}
                """)
                .andReturn()
                .getResponse()
                .getContentAsString();
        int id = JsonPath.read(created, "$.id");
        String address = "/utilisateurs/" + id;

        send(HttpMethod.PATCH, address, "{\"password\": \"Secret-2\", \"roles\": [\"OP_STOCK\"]}")
                .andExpect(status().isOk());
        send(HttpMethod.PATCH, address, "{\"active\": false, \"firstname\": \"Eve\"}")
                .andExpect(status().isOk());
        send(HttpMethod.PATCH, address, "{\"active\": true}").andExpect(status().isOk());
        send(HttpMethod.DELETE, address, "").andExpect(status().isNoContent());

        assertThat(historyService.getHistory(HistoryType.USER, id))
                .extracting(HistoryEntryDTO::detail)
                .containsExactly(
                        "Compte supprimé",
                        "Champs modifiés : compte réactivé",
                        "Champs modifiés : compte désactivé",
                        "Champs modifiés : rôles, mot de passe",
                        "Compte créé");
    }

    @Test
    @Transactional
    void followsRoles() throws Exception {
        String created = send(HttpMethod.POST, "/roles", "{\"roleLabel\": \"AUDITEUR\"}")
                .andReturn()
                .getResponse()
                .getContentAsString();
        int id = JsonPath.read(created, "$.id");
        send(HttpMethod.PATCH, "/roles/" + id, "{\"roleLabel\": \"CONTROLEUR\"}")
                .andExpect(status().isOk());
        send(HttpMethod.DELETE, "/roles/" + id, "").andExpect(status().isNoContent());

        assertThat(historyService.getHistory(HistoryType.ROLE, id))
                .extracting(HistoryEntryDTO::detail)
                .containsExactly("Rôle CONTROLEUR", "Rôle AUDITEUR → CONTROLEUR", "Rôle AUDITEUR");
    }

    @Test
    void keepsNothingWhenTheActionFails() throws Exception {
        int before = countEntries();

        send(HttpMethod.POST, "/clients", """
                {"lastname": "Durand", "firstname": "Alix",
                 "addresses": [{"streetNumber": "1", "streetName": "rue A", "townId": -1}]}
                """).andExpect(status().isUnprocessableContent());

        assertThat(countEntries()).isEqualTo(before);
    }

    private int countEntries() {
        return jdbcTemplate.queryForObject("SELECT count(*) FROM history_entries", Integer.class);
    }

    private ResultActions send(HttpMethod method, String path, String body) throws Exception {
        return mockMvc.perform(
                request(method, path).contentType(MediaType.APPLICATION_JSON).content(body));
    }
}
