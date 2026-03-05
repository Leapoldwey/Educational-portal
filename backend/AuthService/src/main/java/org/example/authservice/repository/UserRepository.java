package org.example.authservice.repository;

import org.example.authservice.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface UserRepository extends JpaRepository<User, UUID> {
    boolean existsUserByEmail(String email);

    @Query("select u.id from User u")
    Page<UUID> findIds(Pageable pageable);

    @Query("select distinct u from User u left join fetch u.roles r where u.id in :ids")
    List<User> findAllByIdInWithRoles(@Param("ids") List<UUID> ids);

    Optional<User> findUserByEmail(String email);

    @EntityGraph(attributePaths = {"roles"})
    @Query("select u from User u")
    List<User> findAllWithRoles();

    @Query("select u.id " +
            "from User u " +
            "where u.email ilike '%' || :email || '%' " +
            "order by similarity(u.email, :email) desc")
    Page<UUID> findIdsByEmail(@Param("email") String email, Pageable pageable);
}
