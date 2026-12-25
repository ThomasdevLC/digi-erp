package com.digicheese.digi_v2.repositories;

import com.digicheese.digi_v2.models.User;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserRepository extends JpaRepository<User, Integer> {

    Optional<User> findByEmail(String email);

    boolean existsByEmail(String email);

    boolean existsByActiveTrueAndRolesRoleLabelAndIdNot(String roleLabel, Integer id);

    boolean existsByRolesRoleLabel(String roleLabel);

    List<User> findAll();
}
