package io.aifactorylocal.api.data;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;

@Service
public class DataPreparationService {

    private static final long MAX_FILE_SIZE_BYTES = 10L * 1024L * 1024L;

    private final RestClient aiEngineRestClient;

    public DataPreparationService(@Qualifier("aiEngineRestClient") RestClient aiEngineRestClient) {
        this.aiEngineRestClient = aiEngineRestClient;
    }

    public DataPreparationResponse prepare(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new DataPreparationRejectedException("Choose a non-empty CSV file.");
        }
        if (file.getSize() > MAX_FILE_SIZE_BYTES) {
            throw new DataPreparationRejectedException("The CSV exceeds the 10 MB processing limit.");
        }

        String fileName = safeFileName(file.getOriginalFilename());
        if (!fileName.toLowerCase(java.util.Locale.ROOT).endsWith(".csv")) {
            throw new DataPreparationRejectedException("Only .csv files are supported.");
        }

        try {
            PythonDataPreparationResponse response = aiEngineRestClient.post()
                    .uri("/api/v1/data/prepare")
                    .contentType(MediaType.parseMediaType("text/csv"))
                    .header("X-Filename", fileName)
                    .header(HttpHeaders.ACCEPT, MediaType.APPLICATION_JSON_VALUE)
                    .body(file.getBytes())
                    .retrieve()
                    .body(PythonDataPreparationResponse.class);

            if (response == null) {
                throw new AiEngineUnavailableException();
            }

            List<DataPreparationResponse.ColumnProfile> columns = response.columns() == null
                    ? List.of()
                    : response.columns().stream()
                            .map(column -> new DataPreparationResponse.ColumnProfile(
                                    column.name(),
                                    column.inferredType(),
                                    column.nullCount(),
                                    column.distinctCount(),
                                    column.detectedPiiTypes() == null ? List.of() : column.detectedPiiTypes(),
                                    column.maskedValuesCount()
                            ))
                            .toList();

            return new DataPreparationResponse(
                    response.fileName(),
                    response.rowCount(),
                    response.columnCount(),
                    response.maskedCellCount(),
                    columns,
                    response.warnings() == null ? List.of() : response.warnings(),
                    response.anonymizedCsv()
            );
        } catch (HttpClientErrorException exception) {
            throw new DataPreparationRejectedException(
                    "The uploaded CSV was rejected by the local data preparation engine."
            );
        } catch (IOException exception) {
            throw new DataPreparationRejectedException("The uploaded CSV could not be read.", exception);
        } catch (RestClientException exception) {
            throw new AiEngineUnavailableException();
        }
    }

    private String safeFileName(String originalName) {
        if (originalName == null || originalName.isBlank()) {
            return "dataset.csv";
        }
        String normalized = originalName.replace('\\', '/');
        return normalized.substring(normalized.lastIndexOf('/') + 1);
    }
}
