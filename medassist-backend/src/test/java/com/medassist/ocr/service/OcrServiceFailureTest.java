package com.medassist.ocr.service;

import com.medassist.ocr.model.OcrModels;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.reactive.function.client.WebClient;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class OcrServiceFailureTest {

    @Test
    void extractText_whenOcrServiceUnavailable_returnsExplicitFailure() throws Exception {
        WebClient failingClient = mock(WebClient.class);
        when(failingClient.post()).thenThrow(new RuntimeException("OCR service unreachable"));

        OcrService service = new OcrService(failingClient);
        MockMultipartFile syntheticPdf = new MockMultipartFile(
                "file", "synthetic.pdf", "application/pdf", "%PDF-1.4 synthetic".getBytes());

        OcrModels.OcrResult result = service.extractText(syntheticPdf, "en").get();

        assertNotNull(result);
        assertFalse(result.isSuccess());
        assertNotNull(result.getError());
    }
}
