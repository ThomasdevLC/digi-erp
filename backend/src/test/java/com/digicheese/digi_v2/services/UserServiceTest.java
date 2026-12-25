package com.digicheese.digi_v2.services;

import static com.digicheese.digi_v2.TestDtos.fromJson;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.digicheese.digi_v2.dtos.UserCreateDTO;
import com.digicheese.digi_v2.dtos.UserDTO;
import com.digicheese.digi_v2.dtos.UserUpdateDTO;
import com.digicheese.digi_v2.exceptions.BusinessConflictException;
import com.digicheese.digi_v2.exceptions.BusinessRuleException;
import com.digicheese.digi_v2.exceptions.DuplicateResourceException;
import com.digicheese.digi_v2.exceptions.ResourceNotFoundException;
import com.digicheese.digi_v2.models.Role;
import com.digicheese.digi_v2.models.User;
import com.digicheese.digi_v2.repositories.RoleRepository;
import com.digicheese.digi_v2.repositories.UserRepository;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    private static final String PASSWORD_WITH_SPACES = " Secret1! ";

    private static final Role ADMIN = new Role(1, "ADMIN");
    private static final Role OP_COLIS = new Role(2, "OP_COLIS");
    private static final List<Role> KNOWN_ROLES = List.of(ADMIN, OP_COLIS);

    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder(4);

    @Mock
    private UserRepository userRepository;

    @Mock
    private IHistoryService historyService;

    @Mock
    private RoleRepository roleRepository;

    private UserService userService;

    @BeforeEach
    void createService() {
        userService = new UserService(userRepository, roleRepository, passwordEncoder, historyService);
        lenient()
                .when(roleRepository.findByRoleLabelIn(anyCollection()))
                .thenAnswer(invocation -> KNOWN_ROLES.stream()
                        .filter(role ->
                                invocation.<Collection<String>>getArgument(0).contains(role.getRoleLabel()))
                        .toList());
    }

    @Test
    void createsAUserWithAHashedPassword() {
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

        UserDTO created = userService.createUser(creation("new@example.com", PASSWORD_WITH_SPACES));

        ArgumentCaptor<User> saved = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(saved.capture());
        assertThat(created.getEmail()).isEqualTo("new@example.com");
        assertThat(passwordEncoder.matches(
                        PASSWORD_WITH_SPACES, saved.getValue().getPassword()))
                .isTrue();
    }

    @Test
    void refusesToCreateAUserWithAnEmailAlreadyUsed() {
        when(userRepository.existsByEmail("taken@example.com")).thenReturn(true);

        assertThatThrownBy(() -> userService.createUser(creation("taken@example.com", "Secret1!")))
                .isInstanceOf(DuplicateResourceException.class)
                .hasMessage("L'email taken@example.com est déjà utilisé");
        verify(userRepository, never()).save(any());
    }

    @Test
    void keepsPasswordSpacesWhenUpdatingAUser() {
        User user = existingUser(1, "john@example.com");
        when(userRepository.save(user)).thenReturn(user);

        userService.updateUser(1, fromJson(UserUpdateDTO.class, "{\"password\": \"" + PASSWORD_WITH_SPACES + "\"}"));

        assertThat(passwordEncoder.matches(PASSWORD_WITH_SPACES, user.getPassword()))
                .isTrue();
        assertThat(passwordEncoder.matches(PASSWORD_WITH_SPACES.trim(), user.getPassword()))
                .isFalse();
    }

    @Test
    void updatesOnlyTheProvidedFields() {
        User user = existingUser(1, "john@example.com");
        when(userRepository.save(user)).thenReturn(user);

        UserDTO updated = userService.updateUser(1, fromJson(UserUpdateDTO.class, "{\"firstname\": \" Jack \"}"));

        assertThat(updated.getFirstname()).isEqualTo("Jack");
        assertThat(updated.getLastname()).isEqualTo("Red");
        assertThat(updated.getEmail()).isEqualTo("john@example.com");
        assertThat(user.getPassword()).isEqualTo("hash");
    }

    @Test
    void refusesToUpdateAUserWithTheEmailOfAnotherOne() {
        existingUser(1, "john@example.com");
        User other = new User(2, "Black", "Anna", "hash", "anna@example.com");
        when(userRepository.findByEmail("anna@example.com")).thenReturn(Optional.of(other));

        assertThatThrownBy(() ->
                        userService.updateUser(1, fromJson(UserUpdateDTO.class, "{\"email\": \"anna@example.com\"}")))
                .isInstanceOf(DuplicateResourceException.class)
                .hasMessage("L'email anna@example.com est déjà utilisé");
        verify(userRepository, never()).save(any());
    }

    @Test
    void acceptsAnUpdateKeepingTheSameEmail() {
        User user = existingUser(1, "john@example.com");
        when(userRepository.findByEmail("john@example.com")).thenReturn(Optional.of(user));
        when(userRepository.save(user)).thenReturn(user);

        UserDTO updated = userService.updateUser(1, fromJson(UserUpdateDTO.class, "{\"email\": \"john@example.com\"}"));

        assertThat(updated.getEmail()).isEqualTo("john@example.com");
    }

    @Test
    void readsUsers() {
        User user = existingUser(1, "john@example.com");
        when(userRepository.findByEmail("john@example.com")).thenReturn(Optional.of(user));
        when(userRepository.findAll()).thenReturn(List.of(user));

        assertThat(userService.getById(1).getId()).isEqualTo(1);
        assertThat(userService.getByEmail("john@example.com").getId()).isEqualTo(1);
        assertThat(userService.getAllUsers()).hasSize(1);
    }

    @Test
    void deletesAUser() {
        User user = existingUser(1, "john@example.com");

        userService.deleteUser(1);

        verify(userRepository).delete(user);
    }

    @Test
    void explainsThatAUserDoesNotExist() {
        assertThatThrownBy(() -> userService.getById(9))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Aucun utilisateur avec l'identifiant 9");
        assertThatThrownBy(() -> userService.getByEmail("x@example.com"))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Aucun utilisateur avec l'email x@example.com");
        assertThatThrownBy(() -> userService.deleteUser(9)).isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void createsAnActiveUserWithItsRolesAndALowercaseEmail() {
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

        UserDTO created = userService.createUser(creation("New@Example.COM", "Secret1!"));

        assertThat(created.getEmail()).isEqualTo("new@example.com");
        assertThat(created.isActive()).isTrue();
        assertThat(created.getRoles()).containsExactly("OP_COLIS");
        verify(userRepository).existsByEmail("new@example.com");
    }

    @Test
    void refusesAnUnknownRole() {
        existingUser(1, "john@example.com");

        assertThatThrownBy(() -> update("{\"roles\": [\"OP_COLIS\", \"PIRATE\"]}"))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessage("Rôle inconnu : PIRATE");
    }

    @Test
    void changesRolesAndStatus() {
        User user = existingUser(1, "john@example.com");
        when(userRepository.save(user)).thenReturn(user);

        UserDTO updated = update("{\"roles\": [\"OP_COLIS\"], \"active\": false}");

        assertThat(updated.getRoles()).containsExactly("OP_COLIS");
        assertThat(updated.isActive()).isFalse();
        assertThat(update("{\"active\": true}").isActive()).isTrue();
    }

    @ParameterizedTest
    @ValueSource(strings = {"{\"active\": false}", "{\"roles\": [\"OP_COLIS\"]}"})
    void protectsTheLastActiveAdmin(String change) {
        User admin = existingUser(1, "admin@example.com");
        admin.setRoles(Set.of(ADMIN));

        assertThatThrownBy(() -> update(change))
                .isInstanceOf(BusinessConflictException.class)
                .hasMessage("Opération impossible : admin@example.com est le dernier administrateur actif");
        assertThatThrownBy(() -> userService.deleteUser(1)).isInstanceOf(BusinessConflictException.class);
        assertThat(admin.isActive()).isTrue();
        assertThat(admin.getRoles()).containsExactly(ADMIN);
        verify(userRepository, never()).delete(any());
    }

    @Test
    void letsAnAdminGoWhenAnotherActiveOneRemains() {
        User admin = existingUser(1, "admin@example.com");
        admin.setRoles(Set.of(ADMIN));
        when(userRepository.existsByActiveTrueAndRolesRoleLabelAndIdNot("ADMIN", 1))
                .thenReturn(true);
        when(userRepository.save(admin)).thenReturn(admin);

        assertThat(update("{\"active\": false}").isActive()).isFalse();
    }

    private UserDTO update(String json) {
        return userService.updateUser(1, fromJson(UserUpdateDTO.class, json));
    }

    private User existingUser(Integer id, String email) {
        User user = new User(id, "Red", "John", "hash", email);
        when(userRepository.findById(id)).thenReturn(Optional.of(user));
        return user;
    }

    private UserCreateDTO creation(String email, String password) {
        return fromJson(UserCreateDTO.class, """
                {"firstname": "New", "lastname": "User", "email": "%s", "password": "%s", "roles": ["OP_COLIS"]}
                """.formatted(email, password));
    }
}
