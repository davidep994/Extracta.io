package com.davidepinna.extracta.controller;

import com.davidepinna.extracta.dto.DocumentResponse;
import com.davidepinna.extracta.dto.RejectDocumentRequest;
import com.davidepinna.extracta.dto.ReviewDetailResponse;
import com.davidepinna.extracta.dto.UpdateInvoiceRequest;
import com.davidepinna.extracta.service.ReviewService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/review")
public class ReviewController {

    private final ReviewService reviewService;

    public ReviewController(ReviewService reviewService) {
        this.reviewService = reviewService;
    }

    @GetMapping
    public Page<DocumentResponse> queue(@PageableDefault(size = 20) Pageable pageable) {
        return reviewService.queue(pageable);
    }

    @GetMapping("/{documentId}")
    public ReviewDetailResponse detail(@PathVariable Long documentId) {
        return reviewService.detail(documentId);
    }

    @PutMapping("/{documentId}")
    public ReviewDetailResponse update(@PathVariable Long documentId,
                                       @Valid @RequestBody UpdateInvoiceRequest request) {
        return reviewService.update(documentId, request);
    }

    @PostMapping("/{documentId}/approve")
    public DocumentResponse approve(@PathVariable Long documentId) {
        return reviewService.approve(documentId);
    }

    @PostMapping("/{documentId}/reject")
    public DocumentResponse reject(@PathVariable Long documentId,
                                   @Valid @RequestBody RejectDocumentRequest request) {
        return reviewService.reject(documentId, request);
    }
}
