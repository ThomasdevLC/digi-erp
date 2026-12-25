package com.digicheese.digi_v2.seeds;

import com.digicheese.digi_v2.models.Role;
import com.digicheese.digi_v2.models.SystemRole;
import com.digicheese.digi_v2.models.User;
import com.digicheese.digi_v2.repositories.RoleRepository;
import com.digicheese.digi_v2.repositories.UserRepository;
import java.util.Set;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
@Profile("dev")
public class DataSeeder implements CommandLineRunner {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;

    public DataSeeder(UserRepository userRepository, RoleRepository roleRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        createUserIfMissing("John", "Red", "john@test.com", "T@1234", SystemRole.ADMIN);
        createUserIfMissing("Anna", "Black", "anna@test.com", "T2@abcd", SystemRole.OP_COLIS);
        createUserIfMissing("Mike", "White", "mike@test.com", "T3@xyz", SystemRole.OP_STOCK);
    }

    private void createUserIfMissing(
            String firstname, String lastname, String email, String password, SystemRole systemRole) {
        if (userRepository.existsByEmail(email)) {
            return;
        }

        Role role = roleRepository.findByRoleLabel(systemRole.name()).orElseThrow();
        User user = new User(null, lastname, firstname, passwordEncoder.encode(password), email);
        user.setRoles(Set.of(role));
        userRepository.save(user);
    }
}
