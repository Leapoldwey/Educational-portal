package org.example.tutorservice.service;

import co.elastic.clients.elasticsearch._types.query_dsl.Query;
import co.elastic.clients.elasticsearch._types.query_dsl.RangeQuery;
import co.elastic.clients.elasticsearch._types.query_dsl.TextQueryType;
import co.elastic.clients.json.JsonData;
import org.example.tutorservice.dto.tutorSearch.TutorSearchRequest;
import org.springframework.util.StringUtils;

public final class TutorQueryBuilder {

    private TutorQueryBuilder() {}

    public static Query build(TutorSearchRequest request) {

        return Query.of(q -> q.bool(b -> {
            if (request != null && StringUtils.hasText(request.query())) {
                b.must(m -> m.bool(bb -> {
                    bb.should(s -> s.multiMatch(mm -> mm
                            .query(request.query())
                            .type(TextQueryType.BoolPrefix)
                            .fields("displayName^2", "bio")
                    ));

                    bb.should(s -> s.nested(n -> n
                            .path("subjects")
                            .query(nq -> nq.multiMatch(mm -> mm
                                    .query(request.query())
                                    .type(TextQueryType.BoolPrefix)
                                    .fields(
                                            "subjects.name.autocomplete^3",
                                            "subjects.name^1"
                                    )
                            ))
                    ));

                    bb.minimumShouldMatch("1");
                    return bb;
                }));
            } else {
                b.must(m -> m.matchAll(ma -> ma));
            }

            if (request.minRating() != null) {
                RangeQuery ratingRange = RangeQuery.of(rq ->
                        rq.untyped(u -> u.field("avgRating").gte(JsonData.of(request.minRating())))
                );
                b.filter(f -> f.range(ratingRange));
            }

            if (request.minHourlyRate() != null || request.maxHourlyRate() != null) {
                RangeQuery rateRange = RangeQuery.of(rq -> rq.untyped(u -> {
                    u.field("hourlyRate");
                    if (request.minHourlyRate() != null) u.gte(JsonData.of(request.minHourlyRate()));
                    if (request.maxHourlyRate() != null) u.lte(JsonData.of(request.maxHourlyRate()));
                    return u;
                }));
                b.filter(f -> f.range(rateRange));
            }

            if (request.minExperienceYears() != null) {
                RangeQuery expRange = RangeQuery.of(rq ->
                        rq.untyped(u -> u.field("experienceYears").gte(JsonData.of(request.minExperienceYears())))
                );
                b.filter(f -> f.range(expRange));
            }

            if (request.grade() != null) {
                b.filter(f -> f.term(t -> t.field("grade").value(request.grade().name())));
            }
            if (request.stage() != null) {
                b.filter(f -> f.term(t -> t.field("stage").value(request.stage().name())));
            }

            boolean hasPosition = request.position() != null && !request.position().isBlank();
            boolean hasCodes = request.subjectCodes() != null && !request.subjectCodes().isEmpty();
            boolean hasNames = request.subjectNames() != null && !request.subjectNames().isEmpty();
            boolean hasLevel = request.subjectLevel() != null;

            if (hasCodes || hasNames || hasLevel) {
                b.filter(f -> f.nested(n -> n
                        .path("subjects")
                        .query(Query.of(nq -> nq.bool(nb -> {

                            if (hasCodes) {
                                request.subjectCodes().forEach(code ->
                                        nb.should(s -> s.term(t -> t
                                                .field("subjects.code")
                                                .value(code)
                                        ))
                                );
                            }

                            if (hasNames) {
                                request.subjectNames().forEach(name ->
                                        nb.should(s -> s.multiMatch(mm -> mm
                                                .query(name)
                                                .type(TextQueryType.BoolPrefix)
                                                .fields(
                                                        "subjects.name.autocomplete^2",
                                                        "subjects.name"
                                                )
                                        ))
                                );
                            }

                            if (hasLevel) {
                                nb.filter(ff -> ff.term(t -> t
                                        .field("subjects.level")
                                        .value(request.subjectLevel())
                                ));
                            }

                            nb.filter(ff -> ff.term(t -> t
                                    .field("subjects.isActive")
                                    .value(true)
                            ));

                            if (hasCodes || hasNames) {
                                nb.minimumShouldMatch("1");
                            }

                            return nb;
                        })))
                ));
            }

            if (hasPosition) {
                b.filter(f -> f.nested(n -> n
                        .path("experiences")
                        .query(Query.of(nq -> nq.bool(nb -> {
                            nb.must(m -> m.match(mt -> mt.field("experiences.position").query(request.position())));
                            return nb;
                        })))
                ));
            }

            if (request.languages() != null && !request.languages().isEmpty()) {
                b.filter(f -> f.bool(lb -> {
                    request.languages().forEach(lang ->
                            lb.should(s -> s.term(t -> t
                                    .field("languages")
                                    .value(lang)
                            ))
                    );
                    lb.minimumShouldMatch("1");
                    return lb;
                }));
            }

            return b;
        }));
    }
}