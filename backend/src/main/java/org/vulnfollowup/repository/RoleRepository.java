package org.vulnfollowup.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.vulnfollowup.entity.Role;

import java.util.Optional;

public interface RoleRepository extends JpaRepository<Role, Short> {

    Optional<Role> findByName(String name);
}
