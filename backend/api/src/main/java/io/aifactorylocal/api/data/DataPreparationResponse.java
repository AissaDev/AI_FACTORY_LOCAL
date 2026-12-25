package io.aifactorylocal.api.data;

import java.util.List;

public record DataPreparationResponse(
        String fileName,
        int rowCount,
        int columnCount,
        int maskedCellCount,
        List<ColumnProfile> columns,
        List<String> warnings,
        String anonymizedCsv
) {
    public record ColumnProfile(
            String name,
            String inferredType,
            int nullCount,
            int distinctCount,
            List<String> detectedPiiTypes,
            int maskedValuesCount
    ) {
    }
}
