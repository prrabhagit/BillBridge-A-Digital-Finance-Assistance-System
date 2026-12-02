package com.billbridge.repository;

import com.billbridge.entity.Role;
import com.billbridge.entity.RoleName;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RoleRepository extends JpaRepository<Role, Short> {
    Optional<Role> findByName(RoleName name);
    List<Role> findByNameIn(Collection<RoleName> names);
}
