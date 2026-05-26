package org.example.extractaio.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "extraction_tasks")
@Getter
@Setter
public class ExtractionTask {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(columnDefinition = "TEXT", nullable = false)
    private String rawContent;

    @Column(columnDefinition = "TEXT")
    private String extractedData;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ExtractionType type;

    private String status; // e.g., PENDING, PROCESSED, FAILED

    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
        if (this.status == null) {
            this.status = "PENDING";
        }
    }

    // Genera aquí los Getters, Setters y Constructores (o usa Lombok si lo tienes configurado)
}