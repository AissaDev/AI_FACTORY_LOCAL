package io.aifactorylocal.api.data;

import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/v1/data")
public class DataPreparationController {

    private final DataPreparationService dataPreparationService;

    public DataPreparationController(DataPreparationService dataPreparationService) {
        this.dataPreparationService = dataPreparationService;
    }

    @PostMapping(value = "/prepare", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public DataPreparationResponse prepare(@RequestPart("file") MultipartFile file) {
        return dataPreparationService.prepare(file);
    }
}
