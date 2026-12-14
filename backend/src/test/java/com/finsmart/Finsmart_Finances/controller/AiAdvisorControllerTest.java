package com.finsmart.Finsmart_Finances.controller;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;

import com.finsmart.Finsmart_Finances.dto.ai.AiChatRequest;
import com.finsmart.Finsmart_Finances.dto.ai.FinancialRecommendationsResponse;
import com.finsmart.Finsmart_Finances.service.AiAdvisorService;

@ExtendWith(MockitoExtension.class)
class AiAdvisorControllerTest {

    @Mock private AiAdvisorService aiAdvisorService;
    @Mock private Authentication auth;

    private AiAdvisorController controller;

    @BeforeEach
    void setUp() {
        controller = new AiAdvisorController(aiAdvisorService);
    }

    @Test
    void chat_returns401WhenUnauthenticated() {
        AiChatRequest req = new AiChatRequest();
        req.setMessage("Hello");
        ResponseEntity<?> resp = controller.chat(req, null);
        assertEquals(HttpStatus.UNAUTHORIZED, resp.getStatusCode());
    }

    @Test
    void chat_returns400WhenMessageBlank() {
        when(auth.getName()).thenReturn("vedika");
        AiChatRequest req = new AiChatRequest();
        req.setMessage("   ");
        ResponseEntity<?> resp = controller.chat(req, auth);
        assertEquals(HttpStatus.BAD_REQUEST, resp.getStatusCode());
    }

    @Test
    void analyzeExpenses_returns400OnInvalidPeriod() {
        when(auth.getName()).thenReturn("vedika");
        when(aiAdvisorService.analyzeExpenses("vedika", 13, 2026))
                .thenThrow(new IllegalArgumentException("Month must be between 1 and 12."));
        ResponseEntity<?> resp = controller.analyzeExpenses(13, 2026, auth);
        assertEquals(HttpStatus.BAD_REQUEST, resp.getStatusCode());
    }

    @Test
    void analyzeExpenses_returns503WhenAiServiceUnavailable() {
        when(auth.getName()).thenReturn("vedika");
        when(aiAdvisorService.analyzeExpenses("vedika", 12, 2026))
                .thenThrow(new IllegalStateException("AI service is temporarily busy."));
        ResponseEntity<?> resp = controller.analyzeExpenses(12, 2026, auth);
        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, resp.getStatusCode());
    }

    @Test
    void recommendations_returns200WithPeriodParams() {
        when(auth.getName()).thenReturn("vedika");
        FinancialRecommendationsResponse mockResp = new FinancialRecommendationsResponse();
        mockResp.setPeriodLabel("November 2026");
        when(aiAdvisorService.getRecommendations("vedika", 11, 2026)).thenReturn(mockResp);

        ResponseEntity<?> resp = controller.getRecommendations(11, 2026, auth);
        assertEquals(HttpStatus.OK, resp.getStatusCode());
        assertEquals("November 2026", ((FinancialRecommendationsResponse) resp.getBody()).getPeriodLabel());
    }
}
