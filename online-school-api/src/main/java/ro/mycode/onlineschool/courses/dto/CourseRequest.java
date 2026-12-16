package ro.mycode.onlineschool.courses.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public record CourseRequest(
        @NotBlank(message = "must not be blank")
        @Size(max = 120, message = "must have at most 120 characters")
        String title,
        @Size(max = 2000, message = "must have at most 2000 characters")
        String description,
        @NotNull(message = "must not be null")
        @DecimalMin(value = "0", message = "must be at least 0")
        @Digits(integer = 8, fraction = 2, message = "must have at most 8 integer digits and 2 decimals")
        BigDecimal price,
        @NotNull(message = "must not be null")
        @Min(value = 1, message = "must be at least 1")
        Integer capacity) {
}
