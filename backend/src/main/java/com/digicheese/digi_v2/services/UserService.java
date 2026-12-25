package com.digicheese.digi_v2.services;

import com.digicheese.digi_v2.dtos.UserCreateDTO;
import com.digicheese.digi_v2.dtos.UserDTO;
import com.digicheese.digi_v2.dtos.UserUpdateDTO;
import com.digicheese.digi_v2.exceptions.BusinessConflictException;
import com.digicheese.digi_v2.exceptions.BusinessRuleException;
import com.digicheese.digi_v2.exceptions.DuplicateResourceException;
import com.digicheese.digi_v2.exceptions.ResourceNotFoundException;
import com.digicheese.digi_v2.mappers.UserMapper;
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
import java.util.TreeSet;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class UserService implements IUserService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final IHistoryService historyService;

    public UserService(
            UserRepository userRepository,
            RoleRepository roleRepository,
            PasswordEncoder passwordEncoder,
            IHistoryService historyService) {
        this.historyService = historyService;
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public UserDTO createUser(UserCreateDTO dto) {
        User user = UserMapper.toEntity(dto);

        if (userRepository.existsByEmail(user.getEmail())) {
            throw new DuplicateResourceException("L'email " + user.getEmail() + " est déjà utilisé");
        }

        user.setPassword(passwordEncoder.encode(dto.getPassword()));
        user.setRoles(findRoles(dto.getRoles()));

        User saved = userRepository.save(user);
        historyService.record(HistoryType.USER, saved.getId(), HistoryAction.CREATED, "Compte créé");
        return UserMapper.toDTO(saved);
    }

    @Override
    public UserDTO getById(Integer id) {
        User user = userRepository
                .findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Aucun utilisateur avec l'identifiant " + id));

        return UserMapper.toDTO(user);
    }

    @Override
    public UserDTO getByEmail(String email) {
        User user = userRepository
                .findByEmail(User.normalizeEmail(email))
                .orElseThrow(() -> new ResourceNotFoundException("Aucun utilisateur avec l'email " + email));

        return UserMapper.toDTO(user);
    }

    @Override
    public List<UserDTO> getAllUsers() {
        return userRepository.findAll().stream().map(UserMapper::toDTO).toList();
    }

    @Override
    @Transactional
    public UserDTO updateUser(Integer id, UserUpdateDTO dto) {
        User user = userRepository
                .findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Aucun utilisateur avec l'identifiant " + id));

        Set<Role> newRoles = dto.getRoles() == null ? user.getRoles() : findRoles(dto.getRoles());
        boolean newActive = dto.getActive() == null ? user.isActive() : dto.getActive();
        if (!newActive || newRoles.stream().noneMatch(UserService::isAdminRole)) {
            checkAnotherActiveAdminRemains(user);
        }
        ChangeTracker changes = new ChangeTracker().set("rôles", user.getRoles(), newRoles, user::setRoles);
        if (user.isActive() && !newActive) {
            user.invalidateTokens();
        }
        changes.set(newActive ? "compte réactivé" : "compte désactivé", user.isActive(), newActive, user::setActive);

        if (dto.getFirstname() != null && !dto.getFirstname().trim().isEmpty()) {
            changes.set("prénom", user.getFirstname(), dto.getFirstname().trim(), user::setFirstname);
        }

        if (dto.getLastname() != null && !dto.getLastname().trim().isEmpty()) {
            changes.set("nom", user.getLastname(), dto.getLastname().trim(), user::setLastname);
        }

        if (dto.getEmail() != null && !dto.getEmail().trim().isEmpty()) {
            String normalizedEmail = User.normalizeEmail(dto.getEmail());

            userRepository.findByEmail(normalizedEmail).ifPresent(existingUser -> {
                if (!existingUser.getId().equals(user.getId())) {
                    throw new DuplicateResourceException("L'email " + normalizedEmail + " est déjà utilisé");
                }
            });

            changes.set("email", user.getEmail(), normalizedEmail, user::setEmail);
        }

        if (dto.getPassword() != null) {
            user.setPassword(passwordEncoder.encode(dto.getPassword()));
            user.invalidateTokens();
            changes.add("mot de passe");
        }

        User updated = userRepository.save(user);
        if (!changes.isEmpty()) {
            historyService.record(HistoryType.USER, id, HistoryAction.UPDATED, changes.describe());
        }
        return UserMapper.toDTO(updated);
    }

    @Override
    @Transactional
    public void deleteUser(Integer id) {
        User user = userRepository
                .findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Aucun utilisateur avec l'identifiant " + id));

        checkAnotherActiveAdminRemains(user);
        historyService.record(HistoryType.USER, id, HistoryAction.DELETED, "Compte supprimé");
        userRepository.delete(user);
    }

    private Set<Role> findRoles(Set<String> roleLabels) {
        Set<Role> roles = new HashSet<>(roleRepository.findByRoleLabelIn(roleLabels));

        if (roles.size() != roleLabels.size()) {
            Set<String> unknownLabels = new TreeSet<>(roleLabels);
            roles.forEach(role -> unknownLabels.remove(role.getRoleLabel()));
            throw new BusinessRuleException("Rôle inconnu : " + String.join(", ", unknownLabels));
        }

        return roles;
    }

    private void checkAnotherActiveAdminRemains(User user) {
        if (!user.isActive() || !user.hasRole(SystemRole.ADMIN)) {
            return;
        }

        // Two administrators removing each other at the same time have to wait for one another
        roleRepository.findLockedByRoleLabel(SystemRole.ADMIN.name());

        if (!userRepository.existsByActiveTrueAndRolesRoleLabelAndIdNot(SystemRole.ADMIN.name(), user.getId())) {
            throw new BusinessConflictException(
                    "Opération impossible : " + user.getEmail() + " est le dernier administrateur actif");
        }
    }

    private static boolean isAdminRole(Role role) {
        return SystemRole.ADMIN.name().equals(role.getRoleLabel());
    }
}
