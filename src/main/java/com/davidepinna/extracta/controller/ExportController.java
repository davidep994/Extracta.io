package com.davidepinna.extracta.controller;

import com.davidepinna.extracta.dto.InvoiceExport;
import com.davidepinna.extracta.dto.RechnungPilotExport;
import com.davidepinna.extracta.dto.RechnungPilotSendResponse;
import com.davidepinna.extracta.service.ExportService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/export")
public class ExportController {

    private final ExportService exportService;

    public ExportController(ExportService exportService) {
        this.exportService = exportService;
    }

    @GetMapping("/documents/{documentId}.json")
    public InvoiceExport json(@PathVariable Long documentId) {
        return exportService.exportJson(documentId);
    }

    @GetMapping("/documents/{documentId}/rechnungpilot")
    public RechnungPilotExport rechnungPilot(@PathVariable Long documentId) {
        return exportService.exportRechnungPilot(documentId);
    }

    @PostMapping("/documents/{documentId}/send-to-rechnungpilot")
    public RechnungPilotSendResponse sendToRechnungPilot(@PathVariable Long documentId) {
        return exportService.sendToRechnungPilot(documentId);
    }

    @PostMapping(value = "/documents.csv", consumes = MediaType.APPLICATION_JSON_VALUE, produces = "text/csv")
    public ResponseEntity<String> csv(@RequestBody List<Long> documentIds) {
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=extracta-invoices.csv")
                .contentType(MediaType.parseMediaType("text/csv"))
                .body(exportService.exportCsv(documentIds));
    }
}
