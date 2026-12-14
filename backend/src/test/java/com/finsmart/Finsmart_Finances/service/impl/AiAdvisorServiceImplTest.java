package com.finsmart.Finsmart_Finances.service.impl;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.finsmart.Finsmart_Finances.dto.ai.AiChatMessageDTO;
import com.finsmart.Finsmart_Finances.dto.ai.AiChatRequest;
import com.finsmart.Finsmart_Finances.dto.ai.AiChatResponse;
import com.finsmart.Finsmart_Finances.dto.ai.ExpenseAnalysisResponse;
import com.finsmart.Finsmart_Finances.dto.ai.FinancialRecommendationsResponse;
import com.finsmart.Finsmart_Finances.model.Expense;
import com.finsmart.Finsmart_Finances.model.Income;
import com.finsmart.Finsmart_Finances.model.User;
import com.finsmart.Finsmart_Finances.repository.ExpenseRepository;
import com.finsmart.Finsmart_Finances.repository.IncomeRepository;
import com.finsmart.Finsmart_Finances.repository.InvestmentGoalRepository;
import com.finsmart.Finsmart_Finances.repository.StockRepository;
import com.finsmart.Finsmart_Finances.repository.TaxProfileRepository;
import com.finsmart.Finsmart_Finances.repository.UserRepository;
import com.finsmart.Finsmart_Finances.service.GeminiClientService;

@ExtendWith(MockitoExtension.class)
class AiAdvisorServiceImplTest {

    @Mock private UserRepository userRepository;
    @Mock private IncomeRepository incomeRepository;
    @Mock private ExpenseRepository expenseRepository;
    @Mock private InvestmentGoalRepository investmentGoalRepository;
    @Mock private StockRepository stockRepository;
    @Mock private TaxProfileRepository taxProfileRepository;
    @Mock private GeminiClientService geminiClientService;

    private AiAdvisorServiceImpl service;
    private User user;

    @BeforeEach
    void setUp() {
        service = new AiAdvisorServiceImpl(
                userRepository,
                incomeRepository,
                expenseRepository,
                investmentGoalRepository,
                stockRepository,
                taxProfileRepository,
                geminiClientService,
                new ObjectMapper()
        );
        user = new User();
        user.setId(10L);
        user.setUsername("vedika");
        user.setFirstName("Vedika");
    }

    private Expense expense(String category, double amount, LocalDate date) {
        Expense e = new Expense();
        e.setCategory(category);
        e.setAmount(amount);
        e.setExpenseDate(date);
        e.setUser(user);
        return e;
    }

    @Test
    void analyzeExpenses_filtersBySelectedMonthAndComputesExactTotals() {
        when(userRepository.findByUsername("vedika")).thenReturn(user);
        when(incomeRepository.findByUserId(10L)).thenReturn(new Income(1L, 50000.0, user));
        when(expenseRepository.findByUserId(10L)).thenReturn(List.of(
                expense("Rent", 15000, LocalDate.of(2026, 12, 1)),
                expense("Food", 5000, LocalDate.of(2026, 12, 10)),
                expense("Trip", 30000, LocalDate.of(2026, 11, 18))
        ));
        when(investmentGoalRepository.findByUserId(10L)).thenReturn(List.of());
        when(stockRepository.findAll()).thenReturn(List.of());
        when(taxProfileRepository.findByUserId(10L)).thenReturn(List.of());
        when(geminiClientService.generateContent(anyString(), anyList(), eq(true)))
                .thenReturn("```json\n{\"summary\":\"December spending was ₹20,000.\",\"insights\":[\"Rent is 75% of spending.\",\"Savings rate is 60%.\"]}\n```");

        ExpenseAnalysisResponse resp = service.analyzeExpenses("vedika", 12, 2026);

        assertEquals(12, resp.getMonth());
        assertEquals(2026, resp.getYear());
        assertEquals("December 2026", resp.getPeriodLabel());
        assertTrue(resp.isHasIncomeData());
        assertTrue(resp.isHasExpenseData());
        assertEquals(50000.0, resp.getTotalIncome());
        assertEquals(20000.0, resp.getTotalExpenses());
        assertEquals(30000.0, resp.getNetSavings());
        assertEquals(60.0, resp.getSavingsRate());
        assertEquals(2, resp.getExpenseCount());
        assertEquals("Rent", resp.getHighestSpendingCategories().get(0).getCategory());
        assertEquals(75.0, resp.getHighestSpendingCategories().get(0).getPercentage());
        assertEquals(2, resp.getAiInsights().size());
    }

    @Test
    void analyzeExpenses_defaultsToCurrentMonthWhenPeriodOmitted() {
        YearMonth now = YearMonth.now();
        when(userRepository.findByUsername("vedika")).thenReturn(user);
        when(incomeRepository.findByUserId(10L)).thenReturn(new Income(1L, 40000.0, user));
        when(expenseRepository.findByUserId(10L)).thenReturn(List.of());
        when(investmentGoalRepository.findByUserId(10L)).thenReturn(List.of());
        when(stockRepository.findAll()).thenReturn(List.of());
        when(taxProfileRepository.findByUserId(10L)).thenReturn(List.of());
        when(geminiClientService.generateContent(anyString(), anyList(), eq(true)))
                .thenReturn("{\"summary\":\"No expenses this month.\",\"insights\":[\"Start logging expenses.\"]}");

        ExpenseAnalysisResponse resp = service.analyzeExpenses("vedika", null, null);

        assertEquals(now.getMonthValue(), resp.getMonth());
        assertEquals(now.getYear(), resp.getYear());
        assertTrue(resp.isHasIncomeData());
        assertFalse(resp.isHasExpenseData());
        assertEquals(0.0, resp.getTotalExpenses());
        assertEquals(40000.0, resp.getNetSavings());
    }

    @Test
    void analyzeExpenses_handlesMissingIncomeAndMissingExpenses() {
        when(userRepository.findByUsername("vedika")).thenReturn(user);
        when(incomeRepository.findByUserId(10L)).thenReturn(null);
        when(expenseRepository.findByUserId(10L)).thenReturn(List.of());
        when(investmentGoalRepository.findByUserId(10L)).thenReturn(List.of());
        when(stockRepository.findAll()).thenReturn(List.of());
        when(taxProfileRepository.findByUserId(10L)).thenReturn(List.of());
        when(geminiClientService.generateContent(anyString(), anyList(), eq(true)))
                .thenReturn("{\"summary\":\"No financial data yet.\",\"insights\":[\"Add income and expenses.\"]}");

        ExpenseAnalysisResponse resp = service.analyzeExpenses("vedika", 10, 2026);

        assertFalse(resp.isHasIncomeData());
        assertFalse(resp.isHasExpenseData());
        assertEquals(0.0, resp.getTotalIncome());
        assertEquals(0.0, resp.getTotalExpenses());
        assertEquals(0.0, resp.getNetSavings());
        assertEquals(0.0, resp.getSavingsRate());
    }

    @Test
    void analyzeExpenses_rejectsInvalidMonthAndYear() {
        when(userRepository.findByUsername("vedika")).thenReturn(user);
        assertThrows(IllegalArgumentException.class, () -> service.analyzeExpenses("vedika", 13, 2026));
        assertThrows(IllegalArgumentException.class, () -> service.analyzeExpenses("vedika", 0, 2026));
        assertThrows(IllegalArgumentException.class, () -> service.analyzeExpenses("vedika", 5, 1999));
    }

    @Test
    void getRecommendations_computesTargetSavingsAndNormalizesItems() {
        when(userRepository.findByUsername("vedika")).thenReturn(user);
        when(incomeRepository.findByUserId(10L)).thenReturn(new Income(1L, 80000.0, user));
        when(expenseRepository.findByUserId(10L)).thenReturn(List.of(
                expense("Travel", 20000, LocalDate.of(2026, 11, 10))
        ));
        when(investmentGoalRepository.findByUserId(10L)).thenReturn(List.of());
        when(stockRepository.findAll()).thenReturn(List.of());
        when(taxProfileRepository.findByUserId(10L)).thenReturn(List.of());
        when(geminiClientService.generateContent(anyString(), anyList(), eq(true)))
                .thenReturn("""
                        {
                          "budgetSummary": "Strong savings in November 2026.",
                          "budgetSuggestions": [
                            {"title":"Cap Travel","category":"Travel","suggestedAction":"Set ₹15,000 cap","estimatedMonthlySavings":5000,"reasoning":"Top category","priority":"high"}
                          ],
                          "savingsImprovements": [
                            {"title":"Automate SIP","category":"Savings","suggestedAction":"Auto-debit on payday","estimatedMonthlySavings":-200,"reasoning":"Consistency","priority":"UNKNOWN"}
                          ],
                          "achievableSavingsPlan": "Move ₹32,000 monthly into SIP."
                        }
                        """);

        FinancialRecommendationsResponse resp = service.getRecommendations("vedika", 11, 2026);

        assertEquals("November 2026", resp.getPeriodLabel());
        assertEquals(80000.0, resp.getTotalIncome());
        assertEquals(20000.0, resp.getTotalExpenses());
        assertEquals(60000.0, resp.getCurrentSavings());
        assertEquals(32000.0, resp.getTargetMonthlySavings());
        assertEquals("HIGH", resp.getBudgetSuggestions().get(0).getPriority());
        assertEquals(0.0, resp.getSavingsImprovements().get(0).getEstimatedMonthlySavings());
        assertEquals("MEDIUM", resp.getSavingsImprovements().get(0).getPriority());
    }

    @Test
    void chat_passesSelectedPeriodContextAndHistoryToGemini() {
        when(userRepository.findByUsername("vedika")).thenReturn(user);
        when(incomeRepository.findByUserId(10L)).thenReturn(new Income(1L, 50000.0, user));
        when(expenseRepository.findByUserId(10L)).thenReturn(List.of(
                expense("Trip", 30000, LocalDate.of(2026, 11, 18))
        ));
        when(investmentGoalRepository.findByUserId(10L)).thenReturn(List.of());
        when(stockRepository.findAll()).thenReturn(List.of());
        when(taxProfileRepository.findByUserId(10L)).thenReturn(List.of());
        when(geminiClientService.generateContent(anyString(), anyList(), eq(false)))
                .thenReturn("In November 2026, your Trip expense was ₹30,000.");
        when(geminiClientService.getModel()).thenReturn("gemini-3.1-flash-lite");

        AiChatRequest req = new AiChatRequest();
        req.setMessage("How much did I spend on Trip?");
        req.setMonth(11);
        req.setYear(2026);
        req.setHistory(List.of(new AiChatMessageDTO("assistant", "Hello!")));

        AiChatResponse resp = service.chat("vedika", req);

        ArgumentCaptor<String> sysCaptor = ArgumentCaptor.forClass(String.class);
        verify(geminiClientService).generateContent(sysCaptor.capture(), anyList(), eq(false));
        assertTrue(sysCaptor.getValue().contains("November 2026"));
        assertTrue(sysCaptor.getValue().contains("Trip"));
        assertEquals("gemini-3.1-flash-lite", resp.getModel());
        assertTrue(resp.getReply().contains("30,000"));
    }
}
