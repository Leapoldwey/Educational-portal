package org.example.tutorservice.entity;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.persistence.Id;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.example.tutorservice.dto.LocationDto;
import org.example.tutorservice.dto.tutorSearch.TutorExperienceES;
import org.example.tutorservice.dto.tutorSearch.TutorSubjectES;
import org.example.tutorservice.enums.TutorGrade;
import org.example.tutorservice.enums.TutorGradeStage;
import org.springframework.data.elasticsearch.annotations.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Document(indexName = "tutors")
public class TutorDocument {
    @Id
    private UUID id;

    @JsonProperty("user_id")
    private UUID userId;

    @MultiField(mainField = @Field(type = FieldType.Text, analyzer = "ru_en"),
            otherFields = {@InnerField(suffix = "keyword", type = FieldType.Keyword),
                    @InnerField(
                            suffix = "autocomplete",
                            type = FieldType.Text,
                            analyzer = "autocomplete_analyzer", searchAnalyzer = "ru_en")})
    @JsonProperty("display_name")
    private String displayName;

    @JsonProperty("experience_years")
    private Integer experienceYears;

    private String bio;

    private TutorGrade grade;

    private TutorGradeStage stage;

    @JsonProperty("hourly_rate")
    private Double hourlyRate;

    @JsonProperty("avg_rating")
    private BigDecimal avgRating;

    @Field(type = FieldType.Nested)
    private List<TutorSubjectES> subjects;

    @Field(type = FieldType.Nested)
    private List<TutorExperienceES> experiences;

    @Field(type = FieldType.Object)
    private LocationDto location;
}
