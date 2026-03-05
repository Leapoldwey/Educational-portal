package org.example.tutorservice.service;

import org.example.tutorservice.dto.subject.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.UUID;

public interface SubjectService {
    CreatedSubject create(CreatingSubject creatingSubject);

    UpdatedSubject update(UUID id, UpdatingSubject updatingSubject);

    SubjectDto findById(UUID id);

    SubjectDto findByCode(String code);

    Page<SubjectDto> findAll(Pageable pageable);

    Page<SubjectDto> findSubjectByName(String name, Pageable pageable);

    void deleteById(UUID id);
}
