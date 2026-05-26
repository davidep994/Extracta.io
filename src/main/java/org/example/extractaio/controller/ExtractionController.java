package org.example.extractaio.controller;

import org.example.extractaio.dto.InvoiceResponseRecord;
import org.example.extractaio.service.ExtractionService;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/v1/extractions")
public class ExtractionController {

    private final ExtractionService extractionService;

    // Inyección por constructor
    public ExtractionController(ExtractionService extractionService) {
        this.extractionService = extractionService;
    }

    @PostMapping(value = "/invoice", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<?> extractInvoice(@RequestParam("file") MultipartFile file) {

        if (file.isEmpty()) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Error: El archivo está vacío.");
        }

        String contentType = file.getContentType();
        if (contentType == null || (!contentType.equals("application/pdf") &&
                !contentType.equals("image/jpeg") &&
                !contentType.equals("image/png"))) {
            return ResponseEntity.status(HttpStatus.UNSUPPORTED_MEDIA_TYPE).body("Error: Formato no soportado.");
        }

        try {
            // ¡Llamada al motor de IA!
            InvoiceResponseRecord result = extractionService.extractInvoiceData(file);
            return ResponseEntity.ok(result);

        } catch (Exception e) {
            return ResponseEntity
                    .status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Error al procesar la IA de Ollama: " + e.getMessage());
        }
    }

    @org.springframework.web.bind.annotation.GetMapping
    public ResponseEntity<java.util.List<org.example.extractaio.dto.InvoiceListResponse>> getAllInvoices() {
        return ResponseEntity.ok(extractionService.getAllInvoices());
    }
}