package org.example.authservice.repository;

import org.example.authservice.entity.Role;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public interface RoleRepository extends JpaRepository<Role, UUID> {
    Optional<Role> findByName(String name);

    Set<Role> findByNameIn(Set<String> names);

    boolean existsRoleByName(String name);

    Page<Role> findAll(Pageable pageable);
}
