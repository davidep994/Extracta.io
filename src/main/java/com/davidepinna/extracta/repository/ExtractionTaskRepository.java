package com.davidepinna.extracta.repository;

import com.davidepinna.extracta.model.ExtractionTask;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ExtractionTaskRepository extends JpaRepository<ExtractionTask, Long> {
}
