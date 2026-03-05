package org.example.scheduleservice.repository;

import org.example.scheduleservice.entity.StudentReminder;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.UUID;

public interface StudentReminderRepository extends JpaRepository<StudentReminder, UUID> {
    @Query("select sr from StudentReminder sr where sr.studentId = :studentId")
    Page<StudentReminder> findAllByStudentId(@Param("studentId") UUID studentId, Pageable pageable);
}
