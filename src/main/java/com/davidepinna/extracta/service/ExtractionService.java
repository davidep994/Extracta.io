package com.davidepinna.extracta.service;

import com.davidepinna.extracta.dto.InvoiceResponseRecord;
import com.davidepinna.extracta.model.Invoice;
import com.davidepinna.extracta.model.InvoiceLine;
import com.davidepinna.extracta.repository.CompanyRepository;
import com.davidepinna.extracta.repository.InvoiceRepository;
import com.davidepinna.extracta.security.CurrentUser;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.converter.BeanOutputConverter;
import org.springframework.ai.ollama.api.OllamaChatOptions;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
public class ExtractionService {

    private final ChatModel chatModel;
    private final InvoiceRepository invoiceRepository;
    private final CompanyRepository companyRepository;
    private final CurrentUser currentUser;
    private final BeanOutputConverter<InvoiceResponseRecord> outputConverter;

    public ExtractionService(ChatModel chatModel,
                             InvoiceRepository invoiceRepository,
                             CompanyRepository companyRepository,
                             CurrentUser currentUser) {
        this.chatModel = chatModel;
        this.invoiceRepository = invoiceRepository;
        this.companyRepository = companyRepository;
        this.currentUser = currentUser;
        this.outputConverter = new BeanOutputConverter<>(InvoiceResponseRecord.class);
    }

    @Transactional // Asegura que se guarde todo el bloque de forma consistente
    public InvoiceResponseRecord extractInvoiceData(MultipartFile file) {
        String extractedText = convertFileToText(file);

        String contextPrompt = """
                Eres un sistema experto en análisis de facturas.
                Extrae la información del texto provisto usando estrictamente las claves del formato JSON requerido.
                
                Texto de la factura:
                ------------------------------------------
                {textContent}
                ------------------------------------------
                
                Sé extremadamente conciso. No agregues espacios innecesarios ni saltos de línea extensos.
                Asegúrate de rellenar los campos numéricos (base, tax, total) y la lista 'lines' con sus objetos.
                
                {format}
                """;

        OllamaChatOptions options = OllamaChatOptions.builder()
                .temperature(0.0)
                .numPredict(2048)
                .build();

        String renderText = new org.springframework.ai.chat.prompt.PromptTemplate(contextPrompt)
                .render(java.util.Map.of(
                        "textContent", extractedText,
                        "format", outputConverter.getFormat()
                ));

        Prompt prompt = new Prompt(renderText, options);

        var chatResponse = chatModel.call(prompt);
        String rawJson = chatResponse.getResult().getOutput().getText();

        InvoiceResponseRecord record = outputConverter.convert(rawJson);

        // --- MAPEO Y PERSISTENCIA ---
        if (record != null) {
            Invoice invoice = new Invoice();
            invoice.setCompany(companyRepository.getReferenceById(currentUser.companyId()));
            invoice.setIssuer(record.issuer());
            invoice.setIssuerId(record.issuerId());
            invoice.setClient(record.client());
            invoice.setClientId(record.clientId());
            invoice.setInvoiceDate(record.date());
            invoice.setInvoiceNumber(record.invNum());
            invoice.setBaseAmount(record.base());
            invoice.setTaxAmount(record.tax());
            invoice.setTotalAmount(record.total());
            invoice.setCurrency(record.currency());

            if (record.lines() != null) {
                for (var lineRecord : record.lines()) {
                    InvoiceLine line = new InvoiceLine(
                            lineRecord.desc(),
                            lineRecord.price(),
                            lineRecord.qty(),
                            lineRecord.total()
                    );
                    invoice.addLine(line);
                }
            }

            // Guardar en la base de datos H2
            invoiceRepository.save(invoice);
        }

        return record;
    }

    private String convertFileToText(MultipartFile file) {
        String contentType = file.getContentType();
        if (contentType != null && contentType.equals("application/pdf")) {
            try {
                org.apache.pdfbox.io.RandomAccessRead buffer = new org.apache.pdfbox.io.RandomAccessReadBuffer(file.getBytes());
                try (org.apache.pdfbox.pdmodel.PDDocument document = org.apache.pdfbox.Loader.loadPDF(buffer)) {
                    org.apache.pdfbox.text.PDFTextStripper stripper = new org.apache.pdfbox.text.PDFTextStripper();
                    String pdfText = stripper.getText(document);
                    if (pdfText == null || pdfText.trim().isEmpty()) {
                        throw new RuntimeException("El PDF parece estar vacío o es una imagen.");
                    }
                    return pdfText;
                }
            } catch (java.io.IOException e) {
                throw new RuntimeException("Error al leer PDF: " + e.getMessage(), e);
            }
        }
        throw new IllegalArgumentException("Solo se soportan archivos PDF nativos.");
    }

    /**
     * Recupera todas las facturas procesadas del histórico.
     */
    @Transactional(readOnly = true)
    public java.util.List<com.davidepinna.extracta.dto.InvoiceListResponse> getAllInvoices() {
        return invoiceRepository.findAllByCompanyIdOrderByCreatedAtDesc(currentUser.companyId()).stream()
                .map(invoice -> new com.davidepinna.extracta.dto.InvoiceListResponse(
                        invoice.getId(),
                        invoice.getIssuer(),
                        invoice.getClient(),
                        invoice.getInvoiceDate(),
                        invoice.getInvoiceNumber(),
                        invoice.getTotalAmount(),
                        invoice.getCurrency()
                ))
                .collect(java.util.stream.Collectors.toList());
    }
}