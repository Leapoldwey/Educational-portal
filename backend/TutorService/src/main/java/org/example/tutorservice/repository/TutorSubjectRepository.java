package org.example.tutorservice.repository;

import org.example.tutorservice.entity.TutorSubject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TutorSubjectRepository extends JpaRepository<TutorSubject, UUID> {
    @Query("select ts.id from TutorSubject ts")
    Page<UUID> findIds(Pageable pageable);

    @Query("select distinct ts from TutorSubject ts " +
            "left join fetch ts.tutor tutor " +
            "left join fetch ts.subject subject " +
            "where ts.id in :tutorSubjectIds")
    List<TutorSubject> findAllByIdInWithSubjectAndTutor(@Param("tutorSubjectIds") List<UUID> ids);

    @Query("select ts from TutorSubject ts join fetch ts.subject where ts.tutor.id = :tutorId")
    List<TutorSubject> findByTutorIdWithSubject(@Param("tutorId") UUID tutorId);

    @Query("select ts from TutorSubject ts join fetch ts.subject where ts.tutor.id = :tutorId and ts.isActive = true")
    List<TutorSubject> findActiveByTutorIdWithSubject(@Param("tutorId") UUID tutorId);

    @Query("select ts from TutorSubject ts join fetch ts.subject where ts.tutor.id in :tutorIds")
    List<TutorSubject> findByTutorIdInWithSubject(@Param("tutorIds") List<UUID> tutorIds);

    @Query("select ts from TutorSubject ts " +
            "join fetch ts.subject s " +
            "join fetch ts.tutor t " +
            "where ts.id = :id")
    Optional<TutorSubject> findByIdWithSubjectAndTutor(@Param("id") UUID id);

    @Query("select ts from TutorSubject ts join fetch ts.subject where ts.id = :id")
    Optional<TutorSubject> findByIdWithSubject(@Param("id") UUID id);

    @Query("select ts from TutorSubject ts " +
            "join fetch ts.subject s " +
            "join fetch ts.tutor t")
    List<TutorSubject> findAllWithSubjectAndTutor();

    List<TutorSubject> findByTutorId(UUID tutorId);

    boolean existsByTutorIdAndSubjectId(UUID tutorId, UUID subjectId);
}
