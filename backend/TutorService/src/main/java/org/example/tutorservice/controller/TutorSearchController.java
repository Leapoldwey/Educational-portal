package org.example.tutorservice.controller;

import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.example.tutorservice.dto.tutorSearch.TutorSearchRequest;
import org.example.tutorservice.dto.tutorSearch.TutorSearchResultDto;
import org.example.tutorservice.service.TutorSearchService;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/tutors")
@Tag(name = "Поиск репетиторов", description = "Поиск и автодополнение")
public class TutorSearchController {
    private final TutorSearchService searchService;

    @PostMapping("/search")
    public ResponseEntity<Page<TutorSearchResultDto>> search(@RequestBody TutorSearchRequest req) {
        return ResponseEntity.ok(searchService.search(req));
    }

    @GetMapping("/autocomplete")
    public List<TutorSearchResultDto> autocomplete(@RequestParam("q") String q) {
        return searchService.autocomplete(q);
    }
}
