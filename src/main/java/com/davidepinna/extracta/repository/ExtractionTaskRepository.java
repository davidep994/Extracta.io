package com.davidepinna.extracta.repository;

import com.davidepinna.extracta.model.ExtractionTask;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ExtractionTaskRepository extends JpaRepository<ExtractionTask, Long> {

    Page<ExtractionTask> findAllByCompanyId(Long companyId, Pageable pageable);

    Optional<ExtractionTask> findByIdAndCompanyId(Long id, Long companyId);

    boolean existsByIdAndCompanyId(Long id, Long companyId);
}
