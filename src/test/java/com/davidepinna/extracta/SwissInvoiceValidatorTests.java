package com.davidepinna.extracta;

import com.davidepinna.extracta.model.Invoice;
import com.davidepinna.extracta.model.InvoiceLine;
import com.davidepinna.extracta.model.ValidationStatus;
import com.davidepinna.extracta.service.SwissInvoiceValidator;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class SwissInvoiceValidatorTests {

    @MockitoBean
    private ChatModel chatModel;

    @Autowired
    private SwissInvoiceValidator validator;

    @Test
    void validSwissInvoiceScores100() {
        Invoice invoice = validInvoice();
        var result = validator.validate(invoice);
        assertEquals(ValidationStatus.VALID, result.status());
        assertEquals(100, result.score());
        assertTrue(result.issues().isEmpty());
    }

    @Test
    void mismatchedTotalAndInvalidIbanAreErrors() {
        Invoice invoice = validInvoice();
        invoice.setTotalAmount(new BigDecimal("999.00"));
        invoice.setPaymentIban("CH9300762011623852958");
        var result = validator.validate(invoice);
        assertEquals(ValidationStatus.INVALID, result.status());
        assertTrue(result.issues().stream().anyMatch(i -> i.code().equals("TOTAL_MISMATCH")));
        assertTrue(result.issues().stream().anyMatch(i -> i.code().equals("IBAN_INVALID")));
    }

    @Test
    void qrIbanQrrAndScorChecksWork() {
        assertTrue(validator.isValidQrIban("CH4431999123000889012"));
        assertTrue(validator.isValidQrr("210000000003139471430009017"));
        assertTrue(validator.isValidScor("RF18539007547034"));
        assertFalse(validator.isValidQrr("210000000003139471430009018"));
        assertFalse(validator.isValidScor("RF18539007547035"));
    }

    private Invoice validInvoice() {
        Invoice invoice = new Invoice();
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
        invoice.addLine(new InvoiceLine("Coffee beans", new BigDecimal("100.00"), 2, new BigDecimal("200.00")));
        return invoice;
    }
}
