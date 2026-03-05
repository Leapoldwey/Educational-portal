package org.example.reviewservice.controller;

import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.example.reviewservice.dto.*;
import org.example.reviewservice.service.ReviewService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.validation.BindException;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/reviews")
@Tag(name = "Отзывы", description = "Создание, редактирование, модерация отзывов")
public class ReviewController {
    private final ReviewService reviewService;

    @PostMapping()
    public ResponseEntity<CreatedReview> create(@AuthenticationPrincipal Jwt jwt,
                                                @Valid
                                                @RequestBody CreatingReview creatingReview,
                                                BindingResult bindingResult) throws BindException {
        if (bindingResult.hasErrors()) {
            throw new BindException(bindingResult);
        }

        return new ResponseEntity<>(reviewService.save(
                creatingReview,
                UUID.fromString(jwt.getSubject())),
                HttpStatus.CREATED
        );
    }

    @PutMapping("/{reviewId}")
    public ResponseEntity<UpdatedReview> update(@AuthenticationPrincipal Jwt jwt,
                                                @PathVariable("reviewId") UUID reviewId,
                                                @Valid
                                                @RequestBody UpdatingReview updatingReview,
                                                BindingResult bindingResult) throws BindException {
        if (bindingResult.hasErrors()) {
            throw new BindException(bindingResult);
        }

        return new ResponseEntity<>(reviewService.update(
                reviewId,
                UUID.fromString(jwt.getSubject()),
                updatingReview,
                isAdmin(jwt)),
                HttpStatus.OK
        );
    }

    @PostMapping("/{reviewId}/report")
    public ResponseEntity<Void> reportReview(@AuthenticationPrincipal Jwt jwt,
                                             @PathVariable("reviewId") UUID reviewId) {
        reviewService.reportReview(UUID.fromString(jwt.getSubject()), reviewId);

        return ResponseEntity.ok().build();
    }

    @PostMapping("/{reviewId}/verify")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPERADMIN')")
    public ResponseEntity<Void> verifyReview(@AuthenticationPrincipal Jwt jwt,
                                             @PathVariable("reviewId") UUID reviewId) {
        reviewService.verifiyReview(UUID.fromString(jwt.getSubject()), reviewId);

        return ResponseEntity.ok().build();
    }

    @GetMapping("/reported")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPERADMIN')")
    public ResponseEntity<Page<ReviewDto>> findAllWithStatusReport(
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return ResponseEntity.ok(reviewService.findAllReviewsWithReported(pageable));
    }

    @GetMapping("/{reviewId}")
    public ResponseEntity<ReviewDto> findById(@PathVariable("reviewId") UUID reviewId) {
        return new ResponseEntity<>(reviewService.findById(reviewId), HttpStatus.OK);
    }

    @GetMapping
    public ResponseEntity<Page<ReviewDto>> findAll(
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return new ResponseEntity<>(reviewService.findAll(pageable), HttpStatus.OK);
    }

    @GetMapping("/by-tutor/{tutorId}")
    public ResponseEntity<Page<ReviewDto>> findAllByTutorId(
            @PathVariable("tutorId") UUID tutorId,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return new ResponseEntity<>(reviewService.findAllByTutorId(tutorId, pageable), HttpStatus.OK);
    }

    @GetMapping("/by-student/{studentId}")
    public ResponseEntity<Page<ReviewDto>> findAllByStudentId(
            @PathVariable("studentId") UUID studentId,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return new ResponseEntity<>(reviewService.findAllByStudentId(studentId, pageable), HttpStatus.OK);
    }

    @DeleteMapping("/{reviewId}")
    public ResponseEntity<Valid> delete(@AuthenticationPrincipal Jwt jwt,
                                        @PathVariable("reviewId") UUID reviewId) {
        reviewService.deleteById(
                reviewId,
                UUID.fromString(jwt.getSubject()),
                isAdmin(jwt)
        );

        return ResponseEntity.noContent().build();
    }

    private boolean isAdmin(Jwt jwt) {
        List<String> roles = jwt.getClaimAsStringList("roles");
        if (roles == null) {
            return false;
        }

        return roles.stream()
                .anyMatch(r -> r.equals("ROLE_ADMIN") || r.equals("ROLE_SUPERADMIN")
                );
    }
}
