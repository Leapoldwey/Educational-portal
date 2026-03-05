package org.example.tutorservice.controller;

import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.example.tutorservice.dto.subject.*;
import org.example.tutorservice.service.SubjectService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.BindException;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/subjects")
@Tag(name = "Предметы", description = "Справочник предметов")
public class SubjectController {
    private final SubjectService subjectService;

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPERADMIN')")
    public ResponseEntity<CreatedSubject> create(@Valid @RequestBody CreatingSubject creatingSubject,
                                                 BindingResult bindingResult) throws BindException {
        if (bindingResult.hasErrors()) {
            throw new BindException(bindingResult);
        }

        return new ResponseEntity<>(subjectService.create(creatingSubject), HttpStatus.CREATED);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPERADMIN')")
    public ResponseEntity<UpdatedSubject> update(@PathVariable("id") UUID id,
                                                 @Valid @RequestBody UpdatingSubject updatingSubject,
                                                 BindingResult bindingResult) throws BindException {
        if (bindingResult.hasErrors()) {
            throw new BindException(bindingResult);
        }

        return new ResponseEntity<>(subjectService.update(id, updatingSubject), HttpStatus.OK);
    }

    @GetMapping("/{id}")
    public ResponseEntity<SubjectDto> findById(@PathVariable("id") UUID id) {
        return new ResponseEntity<>(subjectService.findById(id), HttpStatus.OK);
    }

    @GetMapping("/code/{code}")
    public ResponseEntity<SubjectDto> findByCode(@PathVariable("code") String code) {
        return new ResponseEntity<>(subjectService.findByCode(code), HttpStatus.OK);
    }

    @GetMapping
    public ResponseEntity<Page<SubjectDto>> findAll(
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return new ResponseEntity<>(subjectService.findAll(pageable), HttpStatus.OK);
    }

    @GetMapping("/search")
    public ResponseEntity<Page<SubjectDto>> findSubjectByName(@RequestParam("name") String name,
                                                              @PageableDefault(size = 20) Pageable pageable) {
        return new ResponseEntity<>(
                subjectService.findSubjectByName(name, pageable), HttpStatus.OK
        );
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPERADMIN')")
    public ResponseEntity<Void> deleteById(@PathVariable("id") UUID id) {
        subjectService.deleteById(id);

        return ResponseEntity.noContent().build();
    }
}
