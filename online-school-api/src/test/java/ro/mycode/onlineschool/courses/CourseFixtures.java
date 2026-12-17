package ro.mycode.onlineschool.courses;

import java.math.BigDecimal;
import java.time.Instant;
import ro.mycode.onlineschool.courses.dto.CourseRequest;
import ro.mycode.onlineschool.courses.dto.CourseResponse;
import ro.mycode.onlineschool.courses.model.Course;

public final class CourseFixtures {

    public static final Instant CREATED_AT = Instant.parse("2026-01-15T10:00:00Z");
    public static final String FIRST = "Java Basics";
    public static final String SECOND = "Spring Boot";
    public static final String CHANGED = "Java Advanced";

    private CourseFixtures() {
    }

    public static CourseRequest firstRequest() {
        return new CourseRequest(FIRST, "Syntax and collections", new BigDecimal("100.00"), 20);
    }

    public static CourseRequest changedRequest() {
        return new CourseRequest(CHANGED, "Streams and concurrency", new BigDecimal("250.50"), 12);
    }

    public static Course first(Long id) {
        return Course.builder()
                .id(id)
                .title(FIRST)
                .description("Syntax and collections")
                .price(new BigDecimal("100.00"))
                .capacity(20)
                .createdAt(CREATED_AT)
                .build();
    }

    public static Course second(Long id) {
        return Course.builder()
                .id(id)
                .title(SECOND)
                .description("REST APIs with Spring")
                .price(new BigDecimal("180.00"))
                .capacity(15)
                .createdAt(CREATED_AT)
                .build();
    }

    public static CourseResponse firstResponse(Long id) {
        return new CourseResponse(
                id, FIRST, "Syntax and collections", new BigDecimal("100.00"), 20, 20, CREATED_AT);
    }
}
