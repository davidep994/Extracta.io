package com.davidepinna.extracta.service;

import com.davidepinna.extracta.dto.RechnungPilotExport;
import com.davidepinna.extracta.dto.RechnungPilotSendResponse;
import com.davidepinna.extracta.exception.ConflictException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.Map;

@Service
public class RechnungPilotClient {
    private final RestClient restClient;
    private final String email;
    private final String password;

    public RechnungPilotClient(
            @Value("${extracta.rechnungpilot.base-url}") String baseUrl,
            @Value("${extracta.rechnungpilot.email:}") String email,
            @Value("${extracta.rechnungpilot.password:}") String password) {
        this.restClient = RestClient.builder().baseUrl(baseUrl).build();
        this.email = email;
        this.password = password;
    }

    public RechnungPilotSendResponse send(RechnungPilotExport payload) {
        if (email == null || email.isBlank() || password == null || password.isBlank()) {
            throw new ConflictException("RechnungPilot integration is not configured");
        }
        try {
            Map<?, ?> login = restClient.post()
                    .uri("/api/auth/login")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of("email", email, "password", password))
                    .retrieve()
                    .body(Map.class);
            Object token = login == null ? null : login.get("token");
            if (token == null) throw new ConflictException("RechnungPilot login returned no token");
            RechnungPilotSendResponse response = restClient.post()
                    .uri("/api/imports/extracta")
                    .contentType(MediaType.APPLICATION_JSON)
                    .header("Authorization", "Bearer " + token)
                    .body(payload)
                    .retrieve()
                    .body(RechnungPilotSendResponse.class);
            if (response == null) throw new ConflictException("RechnungPilot import returned no response");
            return response;
        } catch (RestClientException ex) {
            throw new ConflictException("Could not send invoice to RechnungPilot: " + ex.getMessage());
        }
    }
}
