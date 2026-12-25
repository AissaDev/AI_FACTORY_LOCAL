package io.aifactorylocal.api.data;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

public record PythonDataPreparationResponse(
        @JsonProperty("file_name") String fileName,
        @JsonProperty("row_count") int rowCount,
        @JsonProperty("column_count") int columnCount,
        @JsonProperty("masked_cell_count") int maskedCellCount,
        List<PythonColumnProfile> columns,
        List<String> warnings,
        @JsonProperty("anonymized_csv") String anonymizedCsv
) {
    public record PythonColumnProfile(
            String name,
            @JsonProperty("inferred_type") String inferredType,
            @JsonProperty("null_count") int nullCount,
            @JsonProperty("distinct_count") int distinctCount,
            @JsonProperty("detected_pii_types") List<String> detectedPiiTypes,
            @JsonProperty("masked_values_count") int maskedValuesCount
    ) {
    }
}
