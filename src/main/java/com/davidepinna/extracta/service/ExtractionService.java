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

    public static final String PROMPT_VERSION = "swiss-invoice-v1";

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

    @Transactional
    public InvoiceResponseRecord extractInvoiceData(MultipartFile file) {
        return extractFromText(convertFileToText(file),
                companyRepository.getReferenceById(currentUser.companyId()));
    }

    @Transactional
    public InvoiceResponseRecord extractFromText(String extractedText,
                                                 com.davidepinna.extracta.model.Company company) {
        return extractInvoiceFromText(extractedText, company).record();
    }

    @Transactional
    public ExtractedInvoice extractInvoiceFromText(String extractedText,
                                                   com.davidepinna.extracta.model.Company company) {

        String contextPrompt = """
                You are an expert invoice extraction system for Swiss companies.
                Extract the information from the invoice text using exactly the JSON keys required by the format.
                Preserve amounts as numbers with two decimals. Do not invent missing values; use null when unknown.

                Invoice text:
                ------------------------------------------
                {textContent}
                ------------------------------------------

                Be extremely concise. Fill the numeric fields (base, tax, total) and the lines list.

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

        Invoice savedInvoice = null;
        if (record != null) {
            Invoice invoice = new Invoice();
            invoice.setCompany(company);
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
            invoice.setDueDate(parseDate(record.dueDate()));
            invoice.setPaymentIban(normalizeIban(record.paymentIban()));
            invoice.setQrIban(normalizeIban(record.qrIban()));
            invoice.setPaymentReference(normalizeReference(record.paymentReference()));
            invoice.setReferenceType(record.referenceType() == null ? null : record.referenceType().trim().toUpperCase());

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

            savedInvoice = invoiceRepository.save(invoice);
        }

        return new ExtractedInvoice(record, savedInvoice);
    }

    private java.time.LocalDate parseDate(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return java.time.LocalDate.parse(value.trim());
        } catch (Exception e) {
            return null;
        }
    }

    private String normalizeIban(String value) {
        return value == null || value.isBlank() ? null : value.replaceAll("\\s+", "").toUpperCase();
    }

    private String normalizeReference(String value) {
        return value == null || value.isBlank() ? null : value.replaceAll("\\s+", "").toUpperCase();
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
                        throw new IllegalArgumentException("The PDF contains no extractable text; scanned PDFs are not supported yet");
                    }
                    return pdfText;
                }
            } catch (java.io.IOException e) {
                throw new IllegalArgumentException("Could not read the PDF", e);
            }
        }
        throw new IllegalArgumentException("Only native PDF files are supported");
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

    public record ExtractedInvoice(InvoiceResponseRecord record, Invoice invoice) {}
}
