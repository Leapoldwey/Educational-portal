package org.example.tutorservice.repository;

import org.example.tutorservice.entity.Subject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface SubjectRepository extends JpaRepository<Subject, UUID> {
    boolean existsByCode(String code);

    Optional<Subject> findByCode(String code);

    @Query("select s " +
            "from Subject s " +
            "where s.name ilike '%' || :name || '%' " +
            "order by similarity(s.name, :name) desc")
    Page<Subject> findAllByName(@Param("name") String name, Pageable pageable);
}
