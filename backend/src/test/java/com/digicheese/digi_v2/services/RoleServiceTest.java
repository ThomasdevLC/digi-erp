package com.digicheese.digi_v2.services;

import static com.digicheese.digi_v2.TestDtos.fromJson;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.digicheese.digi_v2.dtos.RoleCreateDTO;
import com.digicheese.digi_v2.dtos.RoleUpdateDTO;
import com.digicheese.digi_v2.exceptions.BusinessConflictException;
import com.digicheese.digi_v2.exceptions.DuplicateResourceException;
import com.digicheese.digi_v2.exceptions.ResourceNotFoundException;
import com.digicheese.digi_v2.exceptions.SystemRoleException;
import com.digicheese.digi_v2.models.Role;
import com.digicheese.digi_v2.models.SystemRole;
import com.digicheese.digi_v2.models.User;
import com.digicheese.digi_v2.repositories.RoleRepository;
import com.digicheese.digi_v2.repositories.UserRepository;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class RoleServiceTest {

    @Mock
    private RoleRepository roleRepository;

    @Mock
    private IHistoryService historyService;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private RoleService roleService;

    @ParameterizedTest
    @EnumSource(SystemRole.class)
    void refusesToRenameASystemRole(SystemRole systemRole) {
        existingRole(1, systemRole.name());

        assertThatThrownBy(() -> roleService.updateRole(1, renameTo("AUTRE")))
                .isInstanceOf(SystemRoleException.class)
                .hasMessage("Le rôle " + systemRole + " est un rôle système, il ne peut pas être renommé");
        verify(roleRepository, never()).save(any());
    }

    @ParameterizedTest
    @EnumSource(SystemRole.class)
    void refusesToDeleteASystemRole(SystemRole systemRole) {
        existingRole(1, systemRole.name());

        assertThatThrownBy(() -> roleService.deleteRole(1))
                .isInstanceOf(SystemRoleException.class)
                .hasMessage("Le rôle " + systemRole + " est un rôle système, il ne peut pas être supprimé");
        verify(roleRepository, never()).delete(any());
    }

    @Test
    void renamesAnotherRole() {
        Role role = existingRole(4, "AUDITEUR");
        when(roleRepository.save(role)).thenReturn(role);

        assertThat(roleService.updateRole(4, renameTo(" CONTROLEUR ")).getRoleLabel())
                .isEqualTo("CONTROLEUR");
    }

    @Test
    void refusesToRenameARoleWithALabelAlreadyUsed() {
        existingRole(4, "AUDITEUR");
        when(roleRepository.findByRoleLabel("ADMIN")).thenReturn(Optional.of(new Role(1, "ADMIN")));

        assertThatThrownBy(() -> roleService.updateRole(4, renameTo("ADMIN")))
                .isInstanceOf(DuplicateResourceException.class)
                .hasMessage("Le rôle ADMIN existe déjà");
    }

    @Test
    void deletesAnotherRoleAndRemovesItFromItsUsers() {
        Role role = existingRole(4, "AUDITEUR");
        User user = new User(1, "Red", "John", "hash", "john@example.com");
        user.setRoles(new HashSet<>(Set.of(role, new Role(2, "OP_COLIS"))));
        role.setUsers(Set.of(user));

        roleService.deleteRole(4);

        assertThat(user.getRoles()).extracting(Role::getRoleLabel).containsExactly("OP_COLIS");
        verify(roleRepository).delete(role);
    }

    @Test
    void refusesToDeleteTheOnlyRoleOfAUser() {
        Role role = existingRole(4, "AUDITEUR");
        User user = new User(1, "Red", "John", "hash", "john@example.com");
        user.setRoles(Set.of(role));
        role.setUsers(Set.of(user));

        assertThatThrownBy(() -> roleService.deleteRole(4)).isInstanceOf(BusinessConflictException.class);
        verify(roleRepository, never()).delete(any());
    }

    @Test
    void createsARole() {
        when(roleRepository.save(any(Role.class))).thenAnswer(invocation -> invocation.getArgument(0));

        assertThat(roleService
                        .createRole(fromJson(RoleCreateDTO.class, "{\"roleLabel\": \" AUDITEUR \"}"))
                        .getRoleLabel())
                .isEqualTo("AUDITEUR");
    }

    @Test
    void refusesToCreateARoleTwice() {
        when(roleRepository.existsByRoleLabel("ADMIN")).thenReturn(true);

        assertThatThrownBy(() -> roleService.createRole(fromJson(RoleCreateDTO.class, "{\"roleLabel\": \"ADMIN\"}")))
                .isInstanceOf(DuplicateResourceException.class)
                .hasMessage("Le rôle ADMIN existe déjà");
    }

    @Test
    void readsRoles() {
        Role role = existingRole(1, "ADMIN");
        when(roleRepository.findByRoleLabel("ADMIN")).thenReturn(Optional.of(role));
        when(roleRepository.findAll()).thenReturn(List.of(role));

        assertThat(roleService.getById(1).getRoleLabel()).isEqualTo("ADMIN");
        assertThat(roleService.getByRoleLabel(" ADMIN ").getId()).isEqualTo(1);
        assertThat(roleService.getAllRoles()).hasSize(1);
    }

    @Test
    void explainsThatARoleDoesNotExist() {
        assertThatThrownBy(() -> roleService.getById(9))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Aucun rôle avec l'identifiant 9");
        assertThatThrownBy(() -> roleService.getByRoleLabel("X"))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Aucun rôle avec le libellé X");
    }

    private Role existingRole(Integer id, String label) {
        Role role = new Role(id, label);
        when(roleRepository.findById(id)).thenReturn(Optional.of(role));
        return role;
    }

    private RoleUpdateDTO renameTo(String label) {
        return fromJson(RoleUpdateDTO.class, "{\"roleLabel\": \"" + label + "\"}");
    }
}
