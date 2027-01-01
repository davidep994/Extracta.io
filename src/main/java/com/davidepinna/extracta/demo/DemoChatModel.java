package com.davidepinna.extracta.demo;

import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Locale;

@Component
@ConditionalOnProperty(name = "extracta.demo.enabled", havingValue = "true")
public class DemoChatModel implements ChatModel {

    @Override
    public ChatResponse call(Prompt prompt) {
        String text = prompt.getContents().toLowerCase(Locale.ROOT);
        String json = text.contains("blumen")
                ? """
                {"issuer":"Blumen Höngg AG","issuerId":null,"client":"Café Limmat GmbH","clientId":null,
                "date":"2027-01-01","dueDate":"2027-01-31","invNum":"BL-2027-001",
                "lines":[{"description":"Seasonal flowers","price":100.00,"quantity":1,"total":100.00}],
                "base":100.00,"tax":2.60,"total":102.60,"currency":"CHF",
                "paymentIban":"CH9300762011623852957","qrIban":"CH4431999123000889012",
                "paymentReference":"210000000003139471430009017","referenceType":"QRR"}
                """
                : """
                {"issuer":"Supplier AG","issuerId":null,"client":"Café Limmat GmbH","clientId":null,
                "date":"2027-01-01","dueDate":"2027-01-31","invNum":"2027-0001",
                "lines":[{"description":"Coffee beans","price":100.00,"quantity":2,"total":200.00}],
                "base":200.00,"tax":16.20,"total":216.20,"currency":"CHF",
                "paymentIban":"CH9300762011623852957","qrIban":null,
                "paymentReference":null,"referenceType":"NON"}
                """;
        return new ChatResponse(List.of(new Generation(new AssistantMessage(json))));
    }
}
