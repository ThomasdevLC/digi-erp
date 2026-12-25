package com.digicheese.digi_v2.controllers;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.digicheese.digi_v2.dtos.RoleDTO;
import com.digicheese.digi_v2.exceptions.SystemRoleException;
import com.digicheese.digi_v2.services.IRoleService;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

@WebMvcTest(RoleController.class)
class RoleControllerTest extends ControllerTest {

    private static final RoleDTO AUDITOR = new RoleDTO(4, "AUDITEUR");

    @MockitoBean
    private IRoleService roleService;

    @Test
    @WithMockUser(roles = {"OP_COLIS", "OP_STOCK"})
    void isRestrictedToAdministrators() throws Exception {
        mockMvc().perform(get("/roles")).andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void readsRoles() throws Exception {
        when(roleService.getAllRoles()).thenReturn(List.of(AUDITOR));
        when(roleService.getById(4)).thenReturn(AUDITOR);
        when(roleService.getByRoleLabel("AUDITEUR")).thenReturn(AUDITOR);

        mockMvc().perform(get("/roles")).andExpect(jsonPath("$[0].roleLabel").value("AUDITEUR"));
        mockMvc().perform(get("/roles/4")).andExpect(jsonPath("$.id").value(4));
        mockMvc()
                .perform(get("/roles/par-libelle").param("roleLabel", "AUDITEUR"))
                .andExpect(jsonPath("$.id").value(4));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void createsUpdatesAndDeletesARole() throws Exception {
        when(roleService.createRole(any())).thenReturn(AUDITOR);
        when(roleService.updateRole(any(), any())).thenReturn(AUDITOR);

        mockMvc()
                .perform(
                        post("/roles").contentType(MediaType.APPLICATION_JSON).content("{\"roleLabel\": \"AUDITEUR\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(4));
        mockMvc()
                .perform(patch("/roles/4")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"roleLabel\": \"AUDITEUR\"}"))
                .andExpect(status().isOk());
        mockMvc().perform(delete("/roles/4")).andExpect(status().isNoContent());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void returns409ForASystemRole() throws Exception {
        doThrow(new SystemRoleException("Le rôle ADMIN est un rôle système"))
                .when(roleService)
                .deleteRole(1);

        mockMvc()
                .perform(delete("/roles/1"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Le rôle ADMIN est un rôle système"));
    }
}
