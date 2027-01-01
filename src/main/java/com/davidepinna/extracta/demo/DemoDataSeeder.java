package com.davidepinna.extracta.demo;

import com.davidepinna.extracta.model.Company;
import com.davidepinna.extracta.model.DocumentStatus;
import com.davidepinna.extracta.model.Invoice;
import com.davidepinna.extracta.model.InvoiceDocument;
import com.davidepinna.extracta.model.InvoiceLine;
import com.davidepinna.extracta.model.UserAccount;
import com.davidepinna.extracta.model.UserRole;
import com.davidepinna.extracta.repository.CompanyRepository;
import com.davidepinna.extracta.repository.InvoiceDocumentRepository;
import com.davidepinna.extracta.repository.InvoiceRepository;
import com.davidepinna.extracta.repository.UserAccountRepository;
import com.davidepinna.extracta.service.SwissInvoiceValidator;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

@Component
@ConditionalOnProperty(name = "extracta.demo.enabled", havingValue = "true")
public class DemoDataSeeder implements ApplicationRunner {

    public static final String DEMO_EMAIL = "demo@extracta.davidepinna.dev";

    private final CompanyRepository companyRepository;
    private final UserAccountRepository userAccountRepository;
    private final InvoiceRepository invoiceRepository;
    private final InvoiceDocumentRepository documentRepository;
    private final PasswordEncoder passwordEncoder;
    private final SwissInvoiceValidator validator;
    private final String demoPassword;

    public DemoDataSeeder(CompanyRepository companyRepository,
                          UserAccountRepository userAccountRepository,
                          InvoiceRepository invoiceRepository,
                          InvoiceDocumentRepository documentRepository,
                          PasswordEncoder passwordEncoder,
                          SwissInvoiceValidator validator,
                          @Value("${extracta.demo.password}") String demoPassword) {
        this.companyRepository = companyRepository;
        this.userAccountRepository = userAccountRepository;
        this.invoiceRepository = invoiceRepository;
        this.documentRepository = documentRepository;
        this.passwordEncoder = passwordEncoder;
        this.validator = validator;
        this.demoPassword = demoPassword;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (userAccountRepository.findByEmailIgnoreCase(DEMO_EMAIL).isPresent()) {
            return;
        }
        Company company = new Company();
        company.setName("Café Limmat GmbH");
        company.setSlug("cafe-limmat-demo");
        companyRepository.save(company);

        UserAccount owner = new UserAccount();
        owner.setCompany(company);
        owner.setEmail(DEMO_EMAIL);
        owner.setDisplayName("Demo Reviewer");
        owner.setPasswordHash(passwordEncoder.encode(demoPassword));
        owner.setRole(UserRole.OWNER);
        owner.setEnabled(true);
        userAccountRepository.save(owner);

        Invoice invoice = new Invoice();
        invoice.setCompany(company);
        invoice.setIssuer("Supplier AG");
        invoice.setClient("Café Limmat GmbH");
        invoice.setInvoiceDate("2027-01-01");
        invoice.setDueDate(LocalDate.of(2027, 1, 31));
        invoice.setInvoiceNumber("2027-0001");
        invoice.setBaseAmount(new BigDecimal("200.00"));
        invoice.setTaxAmount(new BigDecimal("16.20"));
        invoice.setTotalAmount(new BigDecimal("216.20"));
        invoice.setCurrency("CHF");
        invoice.setPaymentIban("CH9300762011623852957");
        invoice.setReferenceType("NON");
        invoice.addLine(new InvoiceLine("Coffee beans", new BigDecimal("100.00"), 2, new BigDecimal("200.00")));
        invoiceRepository.save(invoice);
        validator.validate(invoice);

        InvoiceDocument document = new InvoiceDocument();
        document.setCompany(company);
        document.setUploadedBy(owner);
        document.setInvoice(invoice);
        document.setOriginalFilename("supplier-ag-2027-0001.pdf");
        document.setContentType("application/pdf");
        document.setSizeBytes(18432);
        document.setSha256("d".repeat(64));
        document.setStatus(DocumentStatus.NEEDS_REVIEW);
        document.setAttemptCount(1);
        document.setExtractedText("Supplier AG\nInvoice 2027-0001\nCafé Limmat GmbH\nCoffee beans 2 x CHF 100.00\nMWST 8.1% CHF 16.20\nTotal CHF 216.20");
        document.setPromptVersion("swiss-invoice-v1");
        document.setModelName("demo-extractor");
        document.setProcessedAt(Instant.now());
        documentRepository.save(document);
    }
}
