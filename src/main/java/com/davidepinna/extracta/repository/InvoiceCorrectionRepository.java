package com.davidepinna.extracta.repository;

import com.davidepinna.extracta.model.InvoiceCorrection;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface InvoiceCorrectionRepository extends JpaRepository<InvoiceCorrection, Long> {

    List<InvoiceCorrection> findAllByDocumentIdOrderByCreatedAtDesc(Long documentId);
}
