package com.davidepinna.extracta;

import com.davidepinna.extracta.demo.DemoChatModel;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.prompt.Prompt;

import static org.junit.jupiter.api.Assertions.assertTrue;

class DemoChatModelTests {

    @Test
    void demoExtractorReturnsSyntheticSwissInvoiceJson() {
        var response = new DemoChatModel().call(new Prompt("Invoice from Supplier AG"));
        String text = response.getResult().getOutput().getText();
        assertTrue(text.contains("2027-0001"));
        assertTrue(text.contains("216.20"));
    }
}
