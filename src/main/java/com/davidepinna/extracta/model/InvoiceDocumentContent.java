package com.davidepinna.extracta.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.MapsId;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "invoice_document_contents")
@Getter
@Setter
@NoArgsConstructor
public class InvoiceDocumentContent {

    @Id
    @Column(name = "document_id")
    private Long documentId;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @MapsId
    @JoinColumn(name = "document_id")
    private InvoiceDocument document;

    @Column(nullable = false)
    private byte[] content;

    public InvoiceDocumentContent(InvoiceDocument document, byte[] content) {
        this.document = document;
        this.content = content;
    }
}
