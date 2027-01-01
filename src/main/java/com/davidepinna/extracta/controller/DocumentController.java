package com.davidepinna.extracta.controller;

import com.davidepinna.extracta.dto.DocumentResponse;
import com.davidepinna.extracta.dto.ValidationResponse;
import com.davidepinna.extracta.model.DocumentStatus;
import com.davidepinna.extracta.service.DocumentProcessingService;
import com.davidepinna.extracta.service.DocumentService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/documents")
public class DocumentController {

    private final DocumentService documentService;
    private final DocumentProcessingService processingService;

    public DocumentController(DocumentService documentService, DocumentProcessingService processingService) {
        this.documentService = documentService;
        this.processingService = processingService;
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<DocumentResponse> upload(@RequestParam("file") MultipartFile file) {
        DocumentResponse response = documentService.upload(file);
        if (!response.duplicate()) {
            processingService.processAsync(response.id());
        }
        return ResponseEntity.status(response.duplicate() ? HttpStatus.OK : HttpStatus.CREATED).body(response);
    }

    @GetMapping
    public Page<DocumentResponse> list(
            @RequestParam(required = false) DocumentStatus status,
            @PageableDefault(size = 20) Pageable pageable) {
        return documentService.list(status, pageable);
    }

    @GetMapping("/{id}")
    public DocumentResponse get(@PathVariable Long id) {
        return documentService.get(id);
    }

    @GetMapping("/{id}/validation")
    public ValidationResponse validation(@PathVariable Long id) {
        return documentService.validation(id);
    }

    @PostMapping("/{id}/process")
    public ResponseEntity<DocumentResponse> process(@PathVariable Long id) {
        DocumentResponse response = documentService.requestProcessing(id);
        processingService.processAsync(id);
        return ResponseEntity.accepted().body(response);
    }
}
