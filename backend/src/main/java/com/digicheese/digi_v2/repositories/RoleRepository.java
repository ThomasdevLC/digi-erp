package com.digicheese.digi_v2.repositories;

import com.digicheese.digi_v2.models.Role;
import jakarta.persistence.LockModeType;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

public interface RoleRepository extends JpaRepository<Role, Integer> {

    Optional<Role> findByRoleLabel(String roleLabel);

    List<Role> findByRoleLabelIn(Collection<String> roleLabels);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Role> findLockedByRoleLabel(String roleLabel);

    boolean existsByRoleLabel(String roleLabel);
}
