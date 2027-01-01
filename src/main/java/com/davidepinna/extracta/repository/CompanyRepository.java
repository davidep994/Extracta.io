package com.davidepinna.extracta.repository;

import com.davidepinna.extracta.model.Company;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface CompanyRepository extends JpaRepository<Company, Long> {

    Optional<Company> findBySlugIgnoreCase(String slug);

    boolean existsBySlugIgnoreCase(String slug);
}
