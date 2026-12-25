package com.digicheese.digi_v2.seeds;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.digicheese.digi_v2.models.Role;
import com.digicheese.digi_v2.models.User;
import com.digicheese.digi_v2.repositories.RoleRepository;
import com.digicheese.digi_v2.repositories.UserRepository;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
class AdminInitializerTest {

    private static final String EMAIL = "admin@example.com";
    private static final String PASSWORD = "Secret-1";
    private static final Validator VALIDATOR =
            Validation.buildDefaultValidatorFactory().getValidator();

    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder(4);

    @Mock
    private UserRepository userRepository;

    @Mock
    private RoleRepository roleRepository;

    @Test
    void createsTheFirstAdmin() {
        Role adminRole = new Role(1, "ADMIN");
        when(roleRepository.findByRoleLabel("ADMIN")).thenReturn(Optional.of(adminRole));

        initializer(EMAIL, PASSWORD).run();

        ArgumentCaptor<User> admin = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(admin.capture());
        assertThat(admin.getValue().getEmail()).isEqualTo(EMAIL);
        assertThat(admin.getValue().getRoles()).containsExactly(adminRole);
        assertThat(passwordEncoder.matches(PASSWORD, admin.getValue().getPassword()))
                .isTrue();
    }

    @Test
    void doesNothingWhenAnAdminAlreadyExists() {
        when(userRepository.existsByRolesRoleLabel("ADMIN")).thenReturn(true);

        assertThatCode(() -> initializer("", "").run()).doesNotThrowAnyException();

        verify(userRepository, never()).save(any());
    }

    @ParameterizedTest
    @CsvSource({
        "'', Secret-1, ADMIN_EMAIL",
        "admin@example.com, '', ADMIN_PASSWORD",
        "admin@example.com, weak, ADMIN_PASSWORD"
    })
    void stopsTheApplicationWhenAVariableIsMissingOrInvalid(String email, String password, String variable) {
        assertThatThrownBy(() -> initializer(email, password).run())
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining(variable);

        verify(userRepository, never()).save(any());
    }

    @Test
    void doesNotPromoteAnExistingUser() {
        when(userRepository.existsByEmail(EMAIL)).thenReturn(true);

        assertThatThrownBy(() -> initializer(EMAIL, PASSWORD).run()).isInstanceOf(IllegalStateException.class);

        verify(userRepository, never()).save(any());
    }

    private AdminInitializer initializer(String email, String password) {
        return new AdminInitializer(userRepository, roleRepository, passwordEncoder, VALIDATOR, email, password);
    }
}
