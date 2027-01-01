package com.davidepinna.extracta.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Entity
@Table(name = "invoice_corrections")
@Getter
@Setter
@NoArgsConstructor
public class InvoiceCorrection {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "document_id", nullable = false)
    private InvoiceDocument document;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "invoice_id", nullable = false)
    private Invoice invoice;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private UserAccount user;

    @Column(name = "field_name", nullable = false, length = 80)
    private String fieldName;

    @Column(name = "old_value", length = 500)
    private String oldValue;

    @Column(name = "new_value", length = 500)
    private String newValue;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    public InvoiceCorrection(InvoiceDocument document, Invoice invoice, UserAccount user,
                             String fieldName, String oldValue, String newValue) {
        this.document = document;
        this.invoice = invoice;
        this.user = user;
        this.fieldName = fieldName;
        this.oldValue = truncate(oldValue);
        this.newValue = truncate(newValue);
    }

    @PrePersist
    void onCreate() {
        createdAt = Instant.now();
    }

    private String truncate(String value) {
        return value == null || value.length() <= 500 ? value : value.substring(0, 500);
    }
}
