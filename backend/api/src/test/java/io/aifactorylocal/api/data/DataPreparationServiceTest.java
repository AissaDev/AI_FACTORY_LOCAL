package io.aifactorylocal.api.data;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class DataPreparationServiceTest {

    @Test
    void uploadsCsvToPythonEngineAndMapsProfileResponse() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        server.expect(requestTo("http://engine.test/api/v1/data/prepare"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("X-Filename", "customers.csv"))
                .andExpect(header("Content-Type", "text/csv"))
                .andRespond(withSuccess("""
                        {
                          "file_name": "customers.csv",
                          "row_count": 2,
                          "column_count": 2,
                          "masked_cell_count": 3,
                          "columns": [{
                            "name": "email",
                            "inferred_type": "string",
                            "null_count": 0,
                            "distinct_count": 2,
                            "detected_pii_types": ["EMAIL"],
                            "masked_values_count": 2
                          }],
                          "warnings": ["Review output before use."],
                          "anonymized_csv": "email\\n[EMAIL_1]\\n[EMAIL_2]\\n"
                        }
                        """, MediaType.APPLICATION_JSON));

        DataPreparationService service = new DataPreparationService(
                builder.baseUrl("http://engine.test").build()
        );
        MockMultipartFile file = new MockMultipartFile(
                "file", "customers.csv", "text/csv", "email\nalice@example.com".getBytes()
        );

        DataPreparationResponse response = service.prepare(file);

        assertThat(response.fileName()).isEqualTo("customers.csv");
        assertThat(response.rowCount()).isEqualTo(2);
        assertThat(response.columns()).hasSize(1);
        assertThat(response.columns().getFirst().detectedPiiTypes()).containsExactly("EMAIL");
        assertThat(response.anonymizedCsv()).contains("[EMAIL_1]");
        server.verify();
    }

    @Test
    void rejectsUnsupportedFilesBeforeCallingTheEngine() {
        DataPreparationService service = new DataPreparationService(
                RestClient.builder().baseUrl("http://engine.test").build()
        );
        MockMultipartFile file = new MockMultipartFile(
                "file", "dataset.xlsx", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                "not a csv".getBytes()
        );

        assertThatThrownBy(() -> service.prepare(file))
                .isInstanceOf(DataPreparationRejectedException.class)
                .hasMessageContaining("Only .csv");
    }

    @Test
    void mapsEngineValidationErrorsToUnprocessableEntity() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        server.expect(requestTo("http://engine.test/api/v1/data/prepare"))
                .andRespond(withStatus(HttpStatus.UNPROCESSABLE_ENTITY));

        DataPreparationService service = new DataPreparationService(
                builder.baseUrl("http://engine.test").build()
        );
        MockMultipartFile file = new MockMultipartFile(
                "file", "valid.csv", "text/csv", "name\nAlice".getBytes()
        );

        assertThatThrownBy(() -> service.prepare(file))
                .isInstanceOf(DataPreparationRejectedException.class);
        server.verify();
    }

    @Test
    void mapsEngineServerErrorsToUnavailable() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        server.expect(requestTo("http://engine.test/api/v1/data/prepare"))
                .andRespond(withStatus(HttpStatus.INTERNAL_SERVER_ERROR));

        DataPreparationService service = new DataPreparationService(
                builder.baseUrl("http://engine.test").build()
        );
        MockMultipartFile file = new MockMultipartFile(
                "file", "valid.csv", "text/csv", "name\nAlice".getBytes()
        );

        assertThatThrownBy(() -> service.prepare(file))
                .isInstanceOf(AiEngineUnavailableException.class);
        server.verify();
    }
}
