package com.skillconnect.enrollment.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.math.BigDecimal;

@JsonIgnoreProperties(ignoreUnknown = true)
public record CourseSummaryDto(
        Long id,
        String title,
        String category,
        String duration,
        String trainer,
        BigDecimal fee
) {
}
