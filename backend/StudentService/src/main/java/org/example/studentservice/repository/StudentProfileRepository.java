package org.example.studentservice.repository;

import org.example.studentservice.entity.StudentProfile;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface StudentProfileRepository extends JpaRepository<StudentProfile, UUID> {
    boolean existsByUserId(UUID userId);

    @Query("select sp.id from StudentProfile sp")
    Page<UUID> findIds(Pageable pageable);

    @Query("select distinct sp from StudentProfile sp left join fetch sp.preferences r where sp.id in :ids")
    List<StudentProfile> findAllByIdInWithPreference(@Param("ids") List<UUID> ids);

    @Query("select sp " +
            "from StudentProfile sp " +
            "where sp.status = 'ACTIVE' " +
            "and sp.displayName ilike '%' || :name || '%' " +
            "order by similarity(sp.displayName, :name) desc")
    Page<StudentProfile> findAllByName(@Param("name") String name, Pageable pageable);

    @Query("select sp from StudentProfile sp left join fetch sp.preferences where sp.id = :id")
    Optional<StudentProfile> findByIdWithPreference(@Param("id") UUID id);

    @Query("select sp from StudentProfile sp join fetch sp.preferences")
    List<StudentProfile> findAllWithPreference();

    @Query("select sp from StudentProfile sp left join fetch sp.preferences where sp.userId = :userId")
    Optional<StudentProfile> findByUserId(@Param("userId") UUID userId);
}
