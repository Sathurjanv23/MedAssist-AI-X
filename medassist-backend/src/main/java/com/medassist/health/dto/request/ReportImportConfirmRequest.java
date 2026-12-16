package com.medassist.health.dto.request;

import jakarta.validation.constraints.NotEmpty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ReportImportConfirmRequest {
    @NotEmpty(message = "At least one measurement must be selected for import")
    private List<String> selectedCandidateIds;
    private LocalDateTime confirmedRecordedAt;
}
