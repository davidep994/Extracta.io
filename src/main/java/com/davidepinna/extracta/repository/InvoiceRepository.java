package com.davidepinna.extracta.repository;

import com.davidepinna.extracta.model.Invoice;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface InvoiceRepository extends JpaRepository<Invoice, Long> {

    List<Invoice> findAllByCompanyIdOrderByCreatedAtDesc(Long companyId);

    Optional<Invoice> findByIdAndCompanyId(Long id, Long companyId);
}
