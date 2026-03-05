package org.example.tutorservice.service.impl;

import org.example.tutorservice.dto.tutorSearch.TutorSearchRequest;
import org.example.tutorservice.dto.tutorSearch.TutorSearchResultDto;
import org.example.tutorservice.entity.TutorDocument;
import org.example.tutorservice.enums.TutorGrade;
import org.example.tutorservice.enums.TutorGradeStage;
import org.example.tutorservice.mapper.TutorDocumentMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.elasticsearch.client.elc.NativeQuery;
import org.springframework.data.elasticsearch.core.ElasticsearchOperations;
import org.springframework.data.elasticsearch.core.SearchHit;
import org.springframework.data.elasticsearch.core.SearchHits;
import org.springframework.data.elasticsearch.core.query.Query;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TutorSearchServiceImplTest {
    @Mock
    private TutorDocumentMapper documentMapper;
    @Mock
    private ElasticsearchOperations operations;
    @Mock
    private SearchHits<TutorDocument> searchHits;
    @Mock
    private SearchHit<TutorDocument> hit1;
    @Mock
    private SearchHit<TutorDocument> hit2;

    @InjectMocks
    private TutorSearchServiceImpl service;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(service, "maxPageSize", 50);
    }

    @Test
    void search_returnsMappedPage_whenHitsPresent() {
        //given
        TutorSearchRequest request = new TutorSearchRequest(
                "Mihail",
                Set.of(),
                Set.of(),
                "beginner",
                Set.of(),
                BigDecimal.valueOf(400),
                BigDecimal.valueOf(2000),
                BigDecimal.valueOf(2000),
                6,
                TutorGrade.SCHOOL,
                TutorGradeStage.BEGINNER,
                "middle",
                null,
                0,
                20
        );
        TutorDocument doc1 = new TutorDocument();
        TutorDocument doc2 = new TutorDocument();
        TutorSearchResultDto dto1 = new TutorSearchResultDto(
                UUID.randomUUID(),
                "Mihail",
                1600.00,
                BigDecimal.valueOf(5),
                6,
                TutorGrade.SCHOOL,
                TutorGradeStage.BEGINNER,
                List.of(),
                "Ekaterinburg"
        );
        TutorSearchResultDto dto2 = new TutorSearchResultDto(
                UUID.randomUUID(),
                "Ivan",
                1600.00,
                BigDecimal.valueOf(5),
                6,
                TutorGrade.SCHOOL,
                TutorGradeStage.BEGINNER,
                List.of(),
                "Ekaterinburg"
        );
        when(hit1.getContent()).thenReturn(doc1);
        when(hit2.getContent()).thenReturn(doc2);
        when(searchHits.getSearchHits()).thenReturn(List.of(hit1, hit2));
        when(searchHits.getTotalHits()).thenReturn(2L);
        when(operations.search(any(Query.class), eq(TutorDocument.class))).thenReturn(searchHits);
        when(documentMapper.toSearchResult(doc1)).thenReturn(dto1);
        when(documentMapper.toSearchResult(doc2)).thenReturn(dto2);

        //when
        Page<TutorSearchResultDto> result = service.search(request);

        //then
        assertThat(result.getTotalElements()).isEqualTo(2);
        assertThat(result.getContent()).containsExactly(dto1, dto2);
        verify(operations).search(any(NativeQuery.class), eq(TutorDocument.class));
    }

    @Test
    void search_respectsMaxPageSize_and_minimums() {
        //given
        TutorSearchRequest request = new TutorSearchRequest(
                "Mihail",
                Set.of(),
                Set.of(),
                "beginner",
                Set.of(),
                BigDecimal.valueOf(400),
                BigDecimal.valueOf(2000),
                BigDecimal.valueOf(2000),
                6,
                TutorGrade.SCHOOL,
                TutorGradeStage.BEGINNER,
                "middle",
                null,
                0,
                20
        );
        when(searchHits.getSearchHits()).thenReturn(List.of());
        when(searchHits.getTotalHits()).thenReturn(0L);
        when(operations.search(any(Query.class), eq(TutorDocument.class))).thenReturn(searchHits);

        //when
        Page<TutorSearchResultDto> page = service.search(request);

        //then
        assertThat(page.getNumber()).isEqualTo(0);
        assertThat(page.getSize()).isEqualTo(20);
        verify(operations).search(any(NativeQuery.class), eq(TutorDocument.class));
    }

    @Test
    void autocomplete_returnsMappedList() {
        //given
        String q = "mihail";
        TutorDocument doc = new TutorDocument();
        TutorSearchResultDto dto = new TutorSearchResultDto(
                UUID.randomUUID(),
                "Mihail",
                1600.00,
                BigDecimal.valueOf(5),
                6,
                TutorGrade.SCHOOL,
                TutorGradeStage.BEGINNER,
                List.of(),
                "Ekaterinburg"
        );        when(hit1.getContent()).thenReturn(doc);
        when(searchHits.getSearchHits()).thenReturn(List.of(hit1));
        when(operations.search(any(Query.class), eq(TutorDocument.class))).thenReturn(searchHits);
        when(documentMapper.toSearchResult(doc)).thenReturn(dto);

        //then
        List<TutorSearchResultDto> list = service.autocomplete(q);

        //then
        assertThat(list).hasSize(1).containsExactly(dto);
        verify(operations).search(any(NativeQuery.class), eq(TutorDocument.class));
    }
}