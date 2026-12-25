package com.digicheese.digi_v2.services;

import com.digicheese.digi_v2.dtos.RoleCreateDTO;
import com.digicheese.digi_v2.dtos.RoleDTO;
import com.digicheese.digi_v2.dtos.RoleUpdateDTO;
import com.digicheese.digi_v2.exceptions.BusinessConflictException;
import com.digicheese.digi_v2.exceptions.DuplicateResourceException;
import com.digicheese.digi_v2.exceptions.ResourceNotFoundException;
import com.digicheese.digi_v2.exceptions.SystemRoleException;
import com.digicheese.digi_v2.mappers.RoleMapper;
import com.digicheese.digi_v2.models.HistoryAction;
import com.digicheese.digi_v2.models.HistoryType;
import com.digicheese.digi_v2.models.Role;
import com.digicheese.digi_v2.models.SystemRole;
import com.digicheese.digi_v2.models.User;
import com.digicheese.digi_v2.repositories.RoleRepository;
import com.digicheese.digi_v2.repositories.UserRepository;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class RoleService implements IRoleService {

    private final RoleRepository roleRepository;
    private final UserRepository userRepository;
    private final IHistoryService historyService;

    public RoleService(RoleRepository roleRepository, UserRepository userRepository, IHistoryService historyService) {
        this.historyService = historyService;
        this.roleRepository = roleRepository;
        this.userRepository = userRepository;
    }

    @Override
    @Transactional
    public RoleDTO createRole(RoleCreateDTO dto) {
        String normalizedRoleLabel = dto.getRoleLabel().trim();

        if (roleRepository.existsByRoleLabel(normalizedRoleLabel)) {
            throw new DuplicateResourceException("Le rôle " + normalizedRoleLabel + " existe déjà");
        }

        Role role = RoleMapper.toEntity(dto);
        role.setRoleLabel(normalizedRoleLabel);

        Role savedRole = roleRepository.save(role);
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
        Role role = roleRepository
                .findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Aucun rôle avec l'identifiant " + id));

        return RoleMapper.toDTO(role);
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
        Role role = roleRepository
                .findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Aucun rôle avec l'identifiant " + id));

        if (dto.getRoleLabel() != null && !dto.getRoleLabel().trim().isEmpty()) {
            String normalizedRoleLabel = dto.getRoleLabel().trim();

            if (SystemRole.isSystemRole(role.getRoleLabel())
                    && !role.getRoleLabel().equals(normalizedRoleLabel)) {
                throw new SystemRoleException(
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

        Role updatedRole = roleRepository.save(role);
        return RoleMapper.toDTO(updatedRole);
    }

    @Override
    @Transactional
    public void deleteRole(Integer id) {
        Role role = roleRepository
                .findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Aucun rôle avec l'identifiant " + id));

        if (SystemRole.isSystemRole(role.getRoleLabel())) {
            throw new SystemRoleException(
                    "Le rôle " + role.getRoleLabel() + " est un rôle système, il ne peut pas être supprimé");
        }

        Set<User> users = new HashSet<>(role.getUsers());

        if (users.stream().anyMatch(user -> user.getRoles().size() == 1)) {
            throw new BusinessConflictException("Le rôle " + role.getRoleLabel()
                    + " ne peut pas être supprimé : des utilisateurs n'ont que ce rôle");
        }

        for (User user : users) {
            user.getRoles().remove(role);
            userRepository.save(user);
        }

        historyService.record(HistoryType.ROLE, id, HistoryAction.DELETED, "Rôle " + role.getRoleLabel());
        roleRepository.delete(role);
    }
}
