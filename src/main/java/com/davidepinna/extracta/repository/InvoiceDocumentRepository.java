package com.davidepinna.extracta.repository;

import com.davidepinna.extracta.model.DocumentStatus;
import com.davidepinna.extracta.model.InvoiceDocument;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface InvoiceDocumentRepository extends JpaRepository<InvoiceDocument, Long> {

    Optional<InvoiceDocument> findByCompanyIdAndSha256(Long companyId, String sha256);

    Optional<InvoiceDocument> findByIdAndCompanyId(Long id, Long companyId);

    Page<InvoiceDocument> findAllByCompanyIdOrderByCreatedAtDesc(Long companyId, Pageable pageable);

    Page<InvoiceDocument> findAllByCompanyIdAndStatusOrderByCreatedAtDesc(
            Long companyId, DocumentStatus status, Pageable pageable);

    List<InvoiceDocument> findAllByStatusAndUpdatedAtBefore(DocumentStatus status, Instant cutoff);
}
