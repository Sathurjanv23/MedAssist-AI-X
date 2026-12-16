package com.medassist.health.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ReportImportCandidateResponse {
    private String id;
    private String name;
    private String metric;
    private Double value;
    private String unit;
    private String rawValue;
    private String rawUnit;
    private LocalDateTime recordedAt;
    private boolean dateNeedsReview;
    private String source;
    private boolean supported;
    private String reason;
}
