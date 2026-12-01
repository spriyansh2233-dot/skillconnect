package com.skillconnect.course.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public record CourseRequest(
        @NotBlank(message = "Course title is required")
        @Size(min = 3, max = 150, message = "Title must be between 3 and 150 characters")
        String title,

        @NotBlank(message = "Category is required")
        @Size(min = 2, max = 100, message = "Category must be between 2 and 100 characters")
        String category,

        @NotBlank(message = "Description is required")
        @Size(min = 10, max = 5000, message = "Description must be between 10 and 5000 characters")
        String description,

        @NotBlank(message = "Duration is required")
        @Size(min = 2, max = 50, message = "Duration must be between 2 and 50 characters")
        String duration,

        @NotBlank(message = "Trainer name is required")
        @Size(min = 2, max = 100, message = "Trainer name must be between 2 and 100 characters")
        String trainer,

        @NotNull(message = "Course fee is required")
        @DecimalMin(value = "0.00", inclusive = true, message = "Fee must be zero or positive")
        @Digits(integer = 8, fraction = 2, message = "Fee must have at most 8 integer digits and 2 decimal places")
        BigDecimal fee
) {
}
