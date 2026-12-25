package io.aifactorylocal.api.data;

import io.aifactorylocal.api.common.ApiExceptionHandler;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(DataPreparationController.class)
@Import(ApiExceptionHandler.class)
class DataPreparationControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private DataPreparationService dataPreparationService;

    @Test
    void returnsPreparedDatasetProfile() throws Exception {
        given(dataPreparationService.prepare(org.mockito.ArgumentMatchers.any()))
                .willReturn(new DataPreparationResponse(
                        "customers.csv", 2, 1, 2,
                        List.of(new DataPreparationResponse.ColumnProfile(
                                "email", "string", 0, 2, List.of("EMAIL"), 2
                        )),
                        List.of("Review output before use."),
                        "email\n[EMAIL_1]\n[EMAIL_2]\n"
                ));

        MockMultipartFile file = new MockMultipartFile(
                "file", "customers.csv", "text/csv", "email\nalice@example.com".getBytes()
        );

        mockMvc.perform(multipart("/api/v1/data/prepare").file(file))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fileName").value("customers.csv"))
                .andExpect(jsonPath("$.maskedCellCount").value(2))
                .andExpect(jsonPath("$.columns[0].detectedPiiTypes[0]").value("EMAIL"))
                .andExpect(jsonPath("$.anonymizedCsv").value("email\n[EMAIL_1]\n[EMAIL_2]\n"));
    }

    @Test
    void returns422WhenPreparationRejectsTheUpload() throws Exception {
        given(dataPreparationService.prepare(org.mockito.ArgumentMatchers.any()))
                .willThrow(new DataPreparationRejectedException("Only .csv files are supported."));

        MockMultipartFile file = new MockMultipartFile(
                "file", "customers.xlsx", "application/octet-stream", "invalid".getBytes()
        );

        mockMvc.perform(multipart("/api/v1/data/prepare").file(file))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.title").value("Dataset preparation rejected"));
    }
}
