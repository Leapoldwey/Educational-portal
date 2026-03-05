package org.example.tutorservice.service;

import lombok.RequiredArgsConstructor;
import org.example.tutorservice.dto.ReviewDto;
import org.example.tutorservice.dto.tutorSearch.TutorExperienceES;
import org.example.tutorservice.dto.tutorSearch.TutorSubjectES;
import org.example.tutorservice.entity.TutorDocument;
import org.example.tutorservice.entity.TutorExperience;
import org.example.tutorservice.entity.TutorProfile;
import org.example.tutorservice.entity.TutorSubject;
import org.example.tutorservice.repository.TutorExperienceRepository;
import org.example.tutorservice.repository.TutorProfileRepository;
import org.example.tutorservice.repository.TutorSubjectRepository;
import org.example.tutorservice.service.client.ReviewClient;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class TutorDocumentBuilder {
    private final ReviewClient reviewClient;
    private final TutorProfileRepository tutorProfileRepository;
    private final TutorSubjectRepository tutorSubjectRepository;
    private final TutorExperienceRepository tutorExperienceRepository;

    public TutorDocument buildWhenUpdatedTutor(UUID tutorId) {
        TutorProfile profile = tutorProfileRepository.findById(tutorId)
                .orElse(null);

        if (profile == null || !profile.isVisible()) {
            return null;
        }

        TutorDocument doc = new TutorDocument();
        doc.setId(profile.getId());
        doc.setUserId(profile.getUserId());
        doc.setDisplayName(profile.getDisplayName());
        doc.setExperienceYears(profile.getExperienceYears());
        doc.setBio(profile.getBio());
        doc.setGrade(profile.getGrade());
        doc.setStage(profile.getStage());
        doc.setHourlyRate(profile.getHourlyRate() == null ? null : profile.getHourlyRate().doubleValue());
        doc.setLocation(profile.getLocation());

        List<TutorSubject> tsList = tutorSubjectRepository.findActiveByTutorIdWithSubject(profile.getId());
        doc.setSubjects(tutorSubjectToDto(tsList));

        List<TutorExperience> expList = tutorExperienceRepository.findByTutorId(profile.getId());
        doc.setExperiences(tutorExperienceToDto(expList));

        ReviewDto reviewDto = reviewClient.getReviewByTutorId(tutorId).orElse(null);
        doc.setAvgRating(reviewDto == null ? null : reviewDto.avgRating());

        return doc;
    }

    public Map<String,Object> buildPartialForReview(UUID tutorId) {
        ReviewDto r = reviewClient.getReviewByTutorId(tutorId)
                .orElse(null);

        Map<String,Object> map = new HashMap<>();
        map.put("avgRating", r == null ? null : r.avgRating());

        return map;
    }


    private List<TutorSubjectES> tutorSubjectToDto(List<TutorSubject> subjects) {
        return subjects.stream()
                .map(ts -> new TutorSubjectES(
                        ts.getId(),
                        ts.getTutor().getId(),
                        ts.getSubject().getId(),
                        ts.getLevel(),
                        ts.getHourlyRate(),
                        ts.getNote(),
                        ts.getIsActive(),
                        ts.getSubject().getName(),
                        ts.getSubject().getCode()
                ))
                .toList();
    }

    private List<TutorExperienceES> tutorExperienceToDto(List<TutorExperience> experiences) {
        return experiences.stream()
                .map(e -> new TutorExperienceES(
                        e.getId(),
                        e.getTutor().getId(),
                        e.getPosition(),
                        e.getOrganization(),
                        e.getDescription(),
                        e.getOrderIndex()
                ))
                .toList();
    }
}
