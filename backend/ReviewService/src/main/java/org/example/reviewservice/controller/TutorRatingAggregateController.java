package org.example.reviewservice.controller;

import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.example.reviewservice.dto.TutorRatingAggregateDto;
import org.example.reviewservice.service.TutorRatingAggregateService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/aggregates")
@Tag(name = "Рейтинги", description = "Агрегированный рейтинг репетитора")
public class TutorRatingAggregateController {
    private final TutorRatingAggregateService aggregateService;

    @GetMapping("/{tutorId}/rating")
    public ResponseEntity<TutorRatingAggregateDto> getRating(@PathVariable("tutorId") UUID tutorId) {
        return new ResponseEntity<>(aggregateService.findByTutorId(tutorId), HttpStatus.OK);
    }
}
