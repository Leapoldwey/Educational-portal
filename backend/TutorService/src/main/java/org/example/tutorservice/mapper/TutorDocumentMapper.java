package org.example.tutorservice.mapper;

import org.example.tutorservice.dto.tutorSearch.TutorSearchResultDto;
import org.example.tutorservice.entity.TutorDocument;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.List;
import java.util.Optional;

@Component
public class TutorDocumentMapper {
    public TutorSearchResultDto toSearchResult(TutorDocument document) {
        List<String> subs = Optional.ofNullable(document.getSubjects())
                .orElse(Collections.emptyList())
                .stream()
                .map(s -> s.name() != null ? s.name() : "")
                .distinct()
                .limit(5)
                .toList();

        String city = document.getLocation() != null ? document.getLocation().city() : null;

        return new TutorSearchResultDto(
                document.getId(),
                document.getDisplayName(),
                document.getHourlyRate(),
                document.getAvgRating(),
                document.getExperienceYears(),
                document.getGrade(),
                document.getStage(),
                subs,
                city
        );
    }
}
