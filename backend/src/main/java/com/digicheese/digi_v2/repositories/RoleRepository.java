package com.digicheese.digi_v2.repositories;

import com.digicheese.digi_v2.models.Role;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RoleRepository extends JpaRepository<Role, Integer> {

    Optional<Role> findByRoleLabel(String roleLabel);

    boolean existsByRoleLabel(String roleLabel);
}
