package org.example.tutorservice.service;

import org.example.tutorservice.dto.tutorSearch.TutorSearchRequest;
import org.example.tutorservice.dto.tutorSearch.TutorSearchResultDto;
import org.springframework.data.domain.Page;

import java.util.List;

public interface TutorSearchService {
    Page<TutorSearchResultDto> search(TutorSearchRequest request);

    List<TutorSearchResultDto> autocomplete(String q);
}
