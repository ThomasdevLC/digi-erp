package com.digicheese.digi_v2.services;

import com.digicheese.digi_v2.dtos.RoleCreateDTO;
import com.digicheese.digi_v2.dtos.RoleDTO;
import com.digicheese.digi_v2.dtos.RoleUpdateDTO;
import com.digicheese.digi_v2.exceptions.BusinessConflictException;
import com.digicheese.digi_v2.exceptions.DuplicateResourceException;
import com.digicheese.digi_v2.exceptions.ResourceNotFoundException;
import com.digicheese.digi_v2.mappers.RoleMapper;
import com.digicheese.digi_v2.models.HistoryAction;
import com.digicheese.digi_v2.models.HistoryType;
import com.digicheese.digi_v2.models.Role;
import com.digicheese.digi_v2.models.SystemRole;
import com.digicheese.digi_v2.models.User;
import com.digicheese.digi_v2.repositories.RoleRepository;
import java.util.List;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class RoleService implements IRoleService {

    private final RoleRepository roleRepository;
    private final IHistoryService historyService;

    public RoleService(RoleRepository roleRepository, IHistoryService historyService) {
        this.historyService = historyService;
        this.roleRepository = roleRepository;
    }

    @Override
    @Transactional
    public RoleDTO createRole(RoleCreateDTO dto) {
        String normalizedRoleLabel = dto.roleLabel().trim();

        if (roleRepository.existsByRoleLabel(normalizedRoleLabel)) {
            throw new DuplicateResourceException("Le rôle " + normalizedRoleLabel + " existe déjà");
        }

        Role savedRole = roleRepository.save(new Role(null, normalizedRoleLabel));
        historyService.record(
                HistoryType.ROLE, savedRole.getId(), HistoryAction.CREATED, "Rôle " + normalizedRoleLabel);

        return RoleMapper.toDTO(savedRole);
    }

    @Override
    public List<RoleDTO> getAllRoles() {
        return roleRepository.findAll().stream().map(RoleMapper::toDTO).toList();
    }

    @Override
    public RoleDTO getById(Integer id) {
        return RoleMapper.toDTO(findRole(id));
    }

    @Override
    public RoleDTO getByRoleLabel(String roleLabel) {
        String normalizedRoleLabel = roleLabel.trim();

        Role role = roleRepository
                .findByRoleLabel(normalizedRoleLabel)
                .orElseThrow(() -> new ResourceNotFoundException("Aucun rôle avec le libellé " + normalizedRoleLabel));

        return RoleMapper.toDTO(role);
    }

    @Override
    @Transactional
    public RoleDTO updateRole(Integer id, RoleUpdateDTO dto) {
        Role role = findRole(id);

        if (dto.roleLabel() != null && !dto.roleLabel().trim().isEmpty()) {
            String normalizedRoleLabel = dto.roleLabel().trim();

            if (SystemRole.isSystemRole(role.getRoleLabel())
                    && !role.getRoleLabel().equals(normalizedRoleLabel)) {
                throw new BusinessConflictException(
                        "Le rôle " + role.getRoleLabel() + " est un rôle système, il ne peut pas être renommé");
            }

            roleRepository.findByRoleLabel(normalizedRoleLabel).ifPresent(existingRole -> {
                if (!existingRole.getId().equals(role.getId())) {
                    throw new DuplicateResourceException("Le rôle " + normalizedRoleLabel + " existe déjà");
                }
            });

            String previousLabel = role.getRoleLabel();
            if (!previousLabel.equals(normalizedRoleLabel)) {
                role.setRoleLabel(normalizedRoleLabel);
                historyService.record(
                        HistoryType.ROLE,
                        id,
                        HistoryAction.UPDATED,
                        "Rôle " + previousLabel + " → " + normalizedRoleLabel);
            }
        }

        return RoleMapper.toDTO(role);
    }

    @Override
    @Transactional
    public void deleteRole(Integer id) {
        Role role = findRole(id);

        if (SystemRole.isSystemRole(role.getRoleLabel())) {
            throw new BusinessConflictException(
                    "Le rôle " + role.getRoleLabel() + " est un rôle système, il ne peut pas être supprimé");
        }

        Set<User> users = role.getUsers();

        if (users.stream().anyMatch(user -> user.getRoles().size() == 1)) {
            throw new BusinessConflictException("Le rôle " + role.getRoleLabel()
                    + " ne peut pas être supprimé : des utilisateurs n'ont que ce rôle");
        }

        users.forEach(user -> user.getRoles().remove(role));

        historyService.record(HistoryType.ROLE, id, HistoryAction.DELETED, "Rôle " + role.getRoleLabel());
        roleRepository.delete(role);
    }

    private Role findRole(Integer id) {
        return roleRepository
                .findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Aucun rôle avec l'identifiant " + id));
    }
}
