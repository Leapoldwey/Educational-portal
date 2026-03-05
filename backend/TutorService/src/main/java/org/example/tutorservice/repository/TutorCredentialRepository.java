package org.example.tutorservice.repository;

import org.example.tutorservice.entity.TutorCredential;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TutorCredentialRepository extends JpaRepository<TutorCredential, UUID> {
    List<TutorCredential> findByTutorId(UUID tutorId);

    @Query("select tc.id from TutorCredential tc where tc.tutor.id = :tutorId")
    Page<UUID> findIdsByTutorId(@Param("tutorId") UUID tutorId, Pageable pageable);

    @Query("select distinct tc from TutorCredential tc join fetch tc.tutor where tc.id in :ids")
    List<TutorCredential> findAllByIdInWithTutor(@Param("ids") List<UUID> ids);

    @Query("select e from TutorCredential e join fetch e.tutor where e.id = :id")
    Optional<TutorCredential> findByIdWithTutor(@Param("id") UUID id);

    boolean existsByFileUrl(String fileUrl);
}
