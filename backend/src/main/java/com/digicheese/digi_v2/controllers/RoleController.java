package com.digicheese.digi_v2.controllers;

import com.digicheese.digi_v2.dtos.RoleCreateDTO;
import com.digicheese.digi_v2.dtos.RoleDTO;
import com.digicheese.digi_v2.dtos.RoleUpdateDTO;
import com.digicheese.digi_v2.services.IRoleService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST controller for roles, available on /roles and restricted to administrators.
 * System roles can neither be renamed nor deleted.
 */
@RestController
@RequestMapping("/roles")
public class RoleController implements RoleControllerSwaggerDoc {

    private final IRoleService roleService;

    public RoleController(IRoleService roleService) {
        this.roleService = roleService;
    }

    /**
     * Returns all the roles.
     *
     * @return the list of roles
     */
    @Override
    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public List<RoleDTO> getRoles() {
        return roleService.getAllRoles();
    }

    /**
     * Returns a role from its identifier.
     *
     * @param id identifier of the role
     * @return the matching role
     */
    @Override
    @GetMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public RoleDTO getRoleById(@PathVariable Integer id) {
        return roleService.getById(id);
    }

    /**
     * Returns a role from its label.
     *
     * @param roleLabel label of the role
     * @return the matching role
     */
    @Override
    @GetMapping("/par-libelle")
    @PreAuthorize("hasRole('ADMIN')")
    public RoleDTO getRoleByLabel(@RequestParam String roleLabel) {
        return roleService.getByRoleLabel(roleLabel);
    }

    /**
     * Creates a role.
     *
     * @param dto data of the role to create
     * @return the created role
     */
    @Override
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    public RoleDTO createRole(@Valid @RequestBody RoleCreateDTO dto) {
        return roleService.createRole(dto);
    }

    /**
     * Renames a role.
     *
     * @param id identifier of the role
     * @param dto fields to update
     * @return the updated role
     */
    @Override
    @PatchMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public RoleDTO updateRole(@PathVariable Integer id, @Valid @RequestBody RoleUpdateDTO dto) {
        return roleService.updateRole(id, dto);
    }

    /**
     * Deletes a role and removes it from its users.
     *
     * @param id identifier of the role
     * @return an empty response
     */
    @Override
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> deleteRole(@PathVariable Integer id) {
        roleService.deleteRole(id);
        return ResponseEntity.noContent().build();
    }
}
