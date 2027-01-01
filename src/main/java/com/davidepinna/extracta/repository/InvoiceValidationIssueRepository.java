package com.davidepinna.extracta.repository;

import com.davidepinna.extracta.model.InvoiceValidationIssue;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface InvoiceValidationIssueRepository extends JpaRepository<InvoiceValidationIssue, Long> {

    List<InvoiceValidationIssue> findAllByInvoiceIdOrderByIdAsc(Long invoiceId);

    void deleteAllByInvoiceId(Long invoiceId);
}
