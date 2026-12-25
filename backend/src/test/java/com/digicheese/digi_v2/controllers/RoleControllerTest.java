package com.digicheese.digi_v2.controllers;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.digicheese.digi_v2.dtos.RoleDTO;
import com.digicheese.digi_v2.services.IRoleService;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpMethod;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

@WebMvcTest(RoleController.class)
class RoleControllerTest extends ControllerTest {

    private static final RoleDTO AUDITOR = new RoleDTO(4, "AUDITEUR");

    @MockitoBean
    private IRoleService roleService;

    @Test
    @WithMockUser(roles = "ADMIN")
    void readsRoles() throws Exception {
        when(roleService.getAllRoles()).thenReturn(List.of(AUDITOR));
        when(roleService.getById(4)).thenReturn(AUDITOR);
        when(roleService.getByRoleLabel("AUDITEUR")).thenReturn(AUDITOR);

        perform(get("/roles")).andExpect(jsonPath("$[0].roleLabel").value("AUDITEUR"));
        perform(get("/roles/4")).andExpect(jsonPath("$.id").value(4));
        perform(get("/roles/par-libelle").param("roleLabel", "AUDITEUR"))
                .andExpect(jsonPath("$.id").value(4));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void createsUpdatesAndDeletesARole() throws Exception {
        when(roleService.createRole(any())).thenReturn(AUDITOR);
        when(roleService.updateRole(any(), any())).thenReturn(AUDITOR);

        send(HttpMethod.POST, "/roles", "{\"roleLabel\": \"AUDITEUR\"}")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(4));
        send(HttpMethod.PATCH, "/roles/4", "{\"roleLabel\": \"AUDITEUR\"}").andExpect(status().isOk());
        perform(delete("/roles/4")).andExpect(status().isNoContent());
    }
}
