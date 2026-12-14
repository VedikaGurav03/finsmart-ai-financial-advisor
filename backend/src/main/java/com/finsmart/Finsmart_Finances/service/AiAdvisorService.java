package com.finsmart.Finsmart_Finances.service;

import com.finsmart.Finsmart_Finances.dto.ai.AiChatRequest;
import com.finsmart.Finsmart_Finances.dto.ai.AiChatResponse;
import com.finsmart.Finsmart_Finances.dto.ai.ExpenseAnalysisResponse;
import com.finsmart.Finsmart_Finances.dto.ai.FinancialRecommendationsResponse;

public interface AiAdvisorService {
    AiChatResponse chat(String username, AiChatRequest request);
    ExpenseAnalysisResponse analyzeExpenses(String username, Integer month, Integer year);
    FinancialRecommendationsResponse getRecommendations(String username, Integer month, Integer year);
}
