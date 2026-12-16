package com.medassist.health.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ReportImportConfirmResponse {
    private String reportId;
    private int importedCount;
    private int skippedCount;
    private List<String> importedMetrics;
}
