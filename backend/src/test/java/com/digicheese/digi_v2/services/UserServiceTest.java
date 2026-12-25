package com.digicheese.digi_v2.services;

import static com.digicheese.digi_v2.TestDtos.fromJson;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.digicheese.digi_v2.dtos.UserCreateDTO;
import com.digicheese.digi_v2.dtos.UserDTO;
import com.digicheese.digi_v2.dtos.UserUpdateDTO;
import com.digicheese.digi_v2.exceptions.DuplicateResourceException;
import com.digicheese.digi_v2.exceptions.ResourceNotFoundException;
import com.digicheese.digi_v2.models.User;
import com.digicheese.digi_v2.repositories.UserRepository;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    private static final String PASSWORD_WITH_SPACES = " Secret1! ";

    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder(4);

    @Mock
    private UserRepository userRepository;

    private UserService userService;

    @BeforeEach
    void createService() {
        userService = new UserService(userRepository, passwordEncoder);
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

    private User existingUser(Integer id, String email) {
        User user = new User(id, "Red", "John", "hash", email);
        when(userRepository.findById(id)).thenReturn(Optional.of(user));
        return user;
    }

    private UserCreateDTO creation(String email, String password) {
        return fromJson(UserCreateDTO.class, """
                {"firstname": "New", "lastname": "User", "email": "%s", "password": "%s"}
                """.formatted(email, password));
    }
}
