package org.example.extractaio.repository;

import org.example.extractaio.model.ExtractionTask;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ExtractionTaskRepository extends JpaRepository<ExtractionTask, Long> {
}
