package com.digicheese.digi_v2.seeds;

import com.digicheese.digi_v2.dtos.UserCreateDTO;
import com.digicheese.digi_v2.models.Role;
import com.digicheese.digi_v2.models.SystemRole;
import com.digicheese.digi_v2.models.User;
import com.digicheese.digi_v2.repositories.RoleRepository;
import com.digicheese.digi_v2.repositories.UserRepository;
import jakarta.validation.Validator;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
@Profile("!dev")
public class AdminInitializer implements CommandLineRunner {

    private static final Logger logger = LoggerFactory.getLogger(AdminInitializer.class);

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final Validator validator;
    private final String email;
    private final String password;

    public AdminInitializer(
            UserRepository userRepository,
            RoleRepository roleRepository,
            PasswordEncoder passwordEncoder,
            Validator validator,
            @Value("${app.admin.email}") String email,
            @Value("${app.admin.password}") String password) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
        this.validator = validator;
        this.email = email;
        this.password = password;
    }

    @Override
    public void run(String... args) {
        if (userRepository.existsByRolesRoleLabel(SystemRole.ADMIN.name())) {
            return;
        }

        checkVariable("ADMIN_EMAIL", "email", email);
        checkVariable("ADMIN_PASSWORD", "password", password);

        if (userRepository.existsByEmail(User.normalizeEmail(email))) {
            throw new IllegalStateException(
                    "ADMIN_EMAIL correspond à un utilisateur existant qui n'est pas administrateur");
        }

        Role adminRole = roleRepository.findByRoleLabel(SystemRole.ADMIN.name()).orElseThrow();
        User admin = new User(null, "Digicheese", "Admin", passwordEncoder.encode(password), email);
        admin.setRoles(Set.of(adminRole));
        userRepository.save(admin);

        logger.info("Premier administrateur créé");
    }

    private void checkVariable(String variable, String property, String value) {
        validator.validateValue(UserCreateDTO.class, property, value).stream()
                .findFirst()
                .ifPresent(violation -> {
                    throw new IllegalStateException("Aucun administrateur en base et variable " + variable
                            + " absente ou invalide : " + violation.getMessage());
                });
    }
}
