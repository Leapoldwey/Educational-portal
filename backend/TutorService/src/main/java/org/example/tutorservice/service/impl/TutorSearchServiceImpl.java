package org.example.tutorservice.service.impl;

import lombok.RequiredArgsConstructor;
import co.elastic.clients.elasticsearch._types.SortOptions;
import co.elastic.clients.elasticsearch._types.SortOrder;
import co.elastic.clients.elasticsearch._types.query_dsl.Query;
import org.example.tutorservice.dto.tutorSearch.TutorSearchRequest;
import org.example.tutorservice.dto.tutorSearch.TutorSearchResultDto;
import org.example.tutorservice.entity.TutorDocument;
import org.example.tutorservice.mapper.TutorDocumentMapper;
import org.example.tutorservice.service.TutorQueryBuilder;
import org.example.tutorservice.service.TutorSearchService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.elasticsearch.client.elc.NativeQuery;
import org.springframework.data.elasticsearch.core.ElasticsearchOperations;
import org.springframework.data.elasticsearch.core.SearchHits;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class TutorSearchServiceImpl implements TutorSearchService {

    private final TutorDocumentMapper documentMapper;
    private final ElasticsearchOperations operations;

    @Value("${spring.data.web.pageable.max-page-size:100}")
    private int maxPageSize;

    @Override
    public Page<TutorSearchResultDto> search(TutorSearchRequest request) {
        Query query = TutorQueryBuilder.build(request);

        int size = Math.min(maxPageSize, Math.max(1, request.size()));
        int page = Math.max(0, request.page());

        var nq = NativeQuery.builder()
                .withQuery(query)
                .withPageable(PageRequest.of(page, size));

        if (request.sort() != null) {
            switch (request.sort()) {
                case RATING_DESC -> nq.withSort(SortOptions.of(s -> s.field(f -> f
                        .field("avgRating")
                        .order(SortOrder.Desc))));
                case PRICE_ASC -> nq.withSort(SortOptions.of(s -> s.field(f -> f
                        .field("hourlyRate")
                        .order(SortOrder.Asc))));
                case PRICE_DESC -> nq.withSort(SortOptions.of(s -> s.field(f -> f
                        .field("hourlyRate")
                        .order(SortOrder.Desc))));
                case EXPERIENCE_DESC -> nq.withSort(SortOptions.of(s -> s.field(f -> f
                        .field("experienceYears")
                        .order(SortOrder.Desc))));
                case SCORE_DESC -> nq.withSort(SortOptions.of(s -> s.score(sc -> sc
                        .order(SortOrder.Desc))));
            }
        }

        SearchHits<TutorDocument> hits = operations.search(nq.build(), TutorDocument.class);

        List<TutorSearchResultDto> content = hits.getSearchHits().stream()
                .map(sh -> documentMapper.toSearchResult(sh.getContent()))
                .toList();

        long total = hits.getTotalHits();
        return new PageImpl<>(content, PageRequest.of(page, size), total);
    }

    @Override
    public List<TutorSearchResultDto> autocomplete(String q) {
        Query autoQuery = Query.of(qb -> qb.matchBoolPrefix(m -> m
                .field("displayName.autocomplete")
                .query(q)
        ));
        var nq = NativeQuery.builder()
                .withQuery(autoQuery)
                .withPageable(PageRequest.of(0, 20));

        SearchHits<TutorDocument> hits = operations.search(nq.build(), TutorDocument.class);

        return hits.getSearchHits().stream()
                .map(h -> documentMapper.toSearchResult(h.getContent()))
                .toList();
    }
}