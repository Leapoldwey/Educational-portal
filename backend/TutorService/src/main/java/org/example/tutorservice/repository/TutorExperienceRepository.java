package org.example.tutorservice.repository;

import org.example.tutorservice.entity.TutorExperience;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TutorExperienceRepository extends JpaRepository<TutorExperience, UUID> {
    @Query("select te.id from TutorExperience te where te.tutor.id = :id " +
            "order by te.orderIndex asc nulls last, te.startDate desc, te.endDate desc")
    Page<UUID> findIdsByTutorId(@Param("id") UUID id, Pageable pageable);

    @Query("select distinct te from TutorExperience te join fetch te.tutor where te.id in :ids " +
            "order by te.orderIndex asc nulls last, te.startDate desc, te.endDate desc")
    List<TutorExperience> findAllByIdInWithTutor(@Param("ids") List<UUID> ids);

    @Query("select te from TutorExperience te where te.tutor.id = :id " +
            "order by te.orderIndex asc nulls last, te.startDate desc, te.endDate desc")
    List<TutorExperience> findByTutorId(@Param("id") UUID tutorId);

    @Query("select e from TutorExperience e join fetch e.tutor where e.id = :id")
    Optional<TutorExperience> findByIdWithTutor(@Param("id") UUID id);

    @Query("select e from TutorExperience e join fetch e.tutor where e.tutor.id = :tutorId " +
            "order by e.orderIndex asc nulls last, e.startDate desc")
    List<TutorExperience> findByTutorIdWithTutor(@Param("tutorId") UUID tutorId);
}
