package com.finsmart.Finsmart_Finances.service.impl;

import java.time.YearMonth;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.finsmart.Finsmart_Finances.dto.ai.AiChatMessageDTO;
import com.finsmart.Finsmart_Finances.dto.ai.AiChatRequest;
import com.finsmart.Finsmart_Finances.dto.ai.AiChatResponse;
import com.finsmart.Finsmart_Finances.dto.ai.CategorySpendingDTO;
import com.finsmart.Finsmart_Finances.dto.ai.ExpenseAnalysisResponse;
import com.finsmart.Finsmart_Finances.dto.ai.FinancialRecommendationsResponse;
import com.finsmart.Finsmart_Finances.dto.ai.RecommendationItemDTO;
import com.finsmart.Finsmart_Finances.model.Expense;
import com.finsmart.Finsmart_Finances.model.Income;
import com.finsmart.Finsmart_Finances.model.InvestmentGoal;
import com.finsmart.Finsmart_Finances.model.SIPGoal;
import com.finsmart.Finsmart_Finances.model.Stock;
import com.finsmart.Finsmart_Finances.model.TaxProfile;
import com.finsmart.Finsmart_Finances.model.User;
import com.finsmart.Finsmart_Finances.repository.ExpenseRepository;
import com.finsmart.Finsmart_Finances.repository.IncomeRepository;
import com.finsmart.Finsmart_Finances.repository.InvestmentGoalRepository;
import com.finsmart.Finsmart_Finances.repository.StockRepository;
import com.finsmart.Finsmart_Finances.repository.TaxProfileRepository;
import com.finsmart.Finsmart_Finances.repository.UserRepository;
import com.finsmart.Finsmart_Finances.service.AiAdvisorService;
import com.finsmart.Finsmart_Finances.service.GeminiClientService;

@Service
public class AiAdvisorServiceImpl implements AiAdvisorService {

    private static final Logger logger = LoggerFactory.getLogger(AiAdvisorServiceImpl.class);

    private final UserRepository userRepository;
    private final IncomeRepository incomeRepository;
    private final ExpenseRepository expenseRepository;
    private final InvestmentGoalRepository investmentGoalRepository;
    private final StockRepository stockRepository;
    private final TaxProfileRepository taxProfileRepository;
    private final GeminiClientService geminiClientService;
    private final ObjectMapper objectMapper;

    public AiAdvisorServiceImpl(
            UserRepository userRepository,
            IncomeRepository incomeRepository,
            ExpenseRepository expenseRepository,
            InvestmentGoalRepository investmentGoalRepository,
            StockRepository stockRepository,
            TaxProfileRepository taxProfileRepository,
            GeminiClientService geminiClientService,
            ObjectMapper objectMapper) {
        this.userRepository = userRepository;
        this.incomeRepository = incomeRepository;
        this.expenseRepository = expenseRepository;
        this.investmentGoalRepository = investmentGoalRepository;
        this.stockRepository = stockRepository;
        this.taxProfileRepository = taxProfileRepository;
        this.geminiClientService = geminiClientService;
        this.objectMapper = objectMapper;
    }

    private User requireUser(String username) {
        User user = userRepository.findByUsername(username);
        if (user == null) {
            throw new IllegalArgumentException("Authenticated user not found: " + username);
        }
        return user;
    }

    private YearMonth resolvePeriod(Integer month, Integer year) {
        YearMonth now = YearMonth.now();
        int resolvedMonth = month != null ? month : now.getMonthValue();
        int resolvedYear = year != null ? year : now.getYear();
        if (resolvedMonth < 1 || resolvedMonth > 12) {
            throw new IllegalArgumentException("Month must be between 1 and 12.");
        }
        if (resolvedYear < 2000 || resolvedYear > 2100) {
            throw new IllegalArgumentException("Year must be between 2000 and 2100.");
        }
        return YearMonth.of(resolvedYear, resolvedMonth);
    }

    private static class FinancialSnapshot {
        User user;
        YearMonth period;
        String periodLabel;
        boolean hasIncomeData;
        boolean hasExpenseData;
        double totalIncome;
        double totalExpenses;
        double netSavings;
        double savingsRate;
        List<Expense> expenses;
        List<CategorySpendingDTO> categoryBreakdown;
        List<CategorySpendingDTO> topCategories;
        List<InvestmentGoal> goals;
        List<Stock> stocks;
        List<TaxProfile> taxProfiles;
    }

    private FinancialSnapshot buildSnapshot(User user, YearMonth period) {
        Long userId = user.getId();
        FinancialSnapshot snap = new FinancialSnapshot();
        snap.user = user;
        snap.period = period;
        snap.periodLabel = period.getMonth().getDisplayName(TextStyle.FULL, Locale.ENGLISH) + " " + period.getYear();

        Income income = incomeRepository.findByUserId(userId);
        snap.hasIncomeData = income != null && income.getAmount() > 0;
        snap.totalIncome = snap.hasIncomeData ? round2(income.getAmount()) : 0.0;

        List<Expense> allExpenses = expenseRepository.findByUserId(userId);
        List<Expense> periodExpenses = (allExpenses != null ? allExpenses : List.<Expense>of()).stream()
                .filter(e -> e.getExpenseDate() != null
                        && e.getExpenseDate().getYear() == period.getYear()
                        && e.getExpenseDate().getMonthValue() == period.getMonthValue())
                .collect(Collectors.toList());
        snap.expenses = periodExpenses;
        snap.hasExpenseData = !periodExpenses.isEmpty();
        snap.totalExpenses = round2(snap.expenses.stream().mapToDouble(Expense::getAmount).sum());
        snap.netSavings = round2(snap.totalIncome - snap.totalExpenses);
        snap.savingsRate = snap.totalIncome > 0
                ? round2((snap.netSavings / snap.totalIncome) * 100.0)
                : 0.0;

        Map<String, List<Expense>> byCategory = snap.expenses.stream()
                .collect(Collectors.groupingBy(e -> e.getCategory() != null ? e.getCategory().trim() : "Uncategorized"));

        List<CategorySpendingDTO> breakdown = new ArrayList<>();
        for (Map.Entry<String, List<Expense>> entry : byCategory.entrySet()) {
            double catTotal = round2(entry.getValue().stream().mapToDouble(Expense::getAmount).sum());
            double pct = snap.totalExpenses > 0 ? round2((catTotal / snap.totalExpenses) * 100.0) : 0.0;
            breakdown.add(new CategorySpendingDTO(entry.getKey(), catTotal, pct, entry.getValue().size()));
        }
        breakdown.sort(Comparator.comparingDouble(CategorySpendingDTO::getAmount).reversed());
        snap.categoryBreakdown = breakdown;
        snap.topCategories = breakdown.stream().limit(3).collect(Collectors.toList());

        List<InvestmentGoal> goals = investmentGoalRepository.findByUserId(userId);
        snap.goals = goals != null ? goals : List.of();

        snap.stocks = stockRepository.findAll().stream()
                .filter(s -> s.getUser() != null && userId.equals(s.getUser().getId()))
                .collect(Collectors.toList());

        List<TaxProfile> taxes = taxProfileRepository.findByUserId(userId);
        snap.taxProfiles = taxes != null ? taxes : List.of();

        return snap;
    }

    private String formatFinancialContext(FinancialSnapshot snap) {
        StringBuilder sb = new StringBuilder();
        sb.append("User: ").append(snap.user.getFirstName()).append(" (").append(snap.user.getUsername()).append(")\n");
        sb.append("Selected Financial Period: ").append(snap.periodLabel).append(" (").append(snap.period).append(")\n");
        sb.append("Currency: INR (₹)\n");
        sb.append("Backend-Calculated Financial Summary for ").append(snap.periodLabel).append(":\n");
        if (snap.hasIncomeData) {
            sb.append(String.format("- Monthly Income: ₹%.2f\n", snap.totalIncome));
        } else {
            sb.append("- Monthly Income: Not recorded (₹0.00)\n");
        }
        if (snap.hasExpenseData) {
            sb.append(String.format("- Total Expenses (%s): ₹%.2f (%d records)\n", snap.periodLabel, snap.totalExpenses, snap.expenses.size()));
        } else {
            sb.append(String.format("- Total Expenses (%s): ₹0.00 (No expenses recorded for this period)\n", snap.periodLabel));
        }
        sb.append(String.format("- Net Savings (%s): ₹%.2f\n", snap.periodLabel, snap.netSavings));
        sb.append(String.format("- Savings Rate (%s): %s\n", snap.periodLabel,
                snap.hasIncomeData ? String.format("%.2f%%", snap.savingsRate) : "N/A (no income recorded)"));

        if (!snap.categoryBreakdown.isEmpty()) {
            sb.append("\nSpending by Category in ").append(snap.periodLabel).append(" (highest first):\n");
            for (CategorySpendingDTO c : snap.categoryBreakdown) {
                sb.append(String.format("- %s: ₹%.2f (%.1f%% of expenses, %d transactions)\n",
                        c.getCategory(), c.getAmount(), c.getPercentage(), c.getTransactionCount()));
            }
        } else {
            sb.append("\nSpending by Category in ").append(snap.periodLabel).append(": No expenses recorded for this period.\n");
        }

        if (!snap.goals.isEmpty()) {
            sb.append("\nInvestment Goals:\n");
            for (InvestmentGoal g : snap.goals) {
                sb.append(String.format("- %s: target ₹%.2f, status=%s, end=%s",
                        g.getGoalName(), g.getTargetAmount(), g.getStatus(), g.getEndDate()));
                if (g instanceof SIPGoal sip && Boolean.TRUE.equals(sip.getIsSIP())) {
                    sb.append(String.format(" [SIP: ₹%.2f %s]", sip.getSipamount(), sip.getSipFrequency()));
                }
                sb.append("\n");
            }
        }

        if (!snap.stocks.isEmpty()) {
            sb.append("\nTracked Stocks:\n");
            for (Stock s : snap.stocks) {
                sb.append(String.format("- %s (%s, %s): current price ₹%.2f\n",
                        s.getSymbol(), s.getExchange(), s.getSector() != null ? s.getSector() : "General", s.getCurrentPrice()));
            }
        }

        if (!snap.taxProfiles.isEmpty()) {
            sb.append("\nTax Profile:\n");
            for (TaxProfile t : snap.taxProfiles) {
                sb.append(String.format("- FY %s: annual income ₹%.2f, deductions ₹%.2f, tax paid ₹%.2f, status=%s\n",
                        t.getFinancialYear(), t.getAnnualIncome(), t.getDeductions(), t.getTaxPaid(), t.getFilingStatus()));
            }
        }

        return sb.toString();
    }

    @Override
    public AiChatResponse chat(String username, AiChatRequest request) {
        User user = requireUser(username);
        YearMonth period = resolvePeriod(request.getMonth(), request.getYear());
        FinancialSnapshot snap = buildSnapshot(user, period);

        String systemInstruction = """
                You are FinSmart AI Financial Advisor, a practical, personalized financial advisor built into the FinSmart application.
                Use ONLY the backend-calculated financial data below for the selected financial period (%s) when citing the user's numbers (never invent figures or contradict these totals).
                Help the user with budgeting, expenses, savings, and investments in clear, concise natural language using INR (₹).
                If the user has no income or no expenses recorded for %s, acknowledge that honestly and still give helpful, actionable guidance.
                Do not provide guaranteed return promises or legal/regulated brokerage advice.

                """.formatted(snap.periodLabel, snap.periodLabel) + formatFinancialContext(snap);

        List<Map<String, Object>> contents = new ArrayList<>();
        if (request.getHistory() != null) {
            int start = Math.max(0, request.getHistory().size() - 10);
            for (int i = start; i < request.getHistory().size(); i++) {
                AiChatMessageDTO msg = request.getHistory().get(i);
                if (msg == null || msg.getContent() == null || msg.getContent().isBlank()) {
                    continue;
                }
                String geminiRole = "assistant".equalsIgnoreCase(msg.getRole()) || "model".equalsIgnoreCase(msg.getRole())
                        ? "model" : "user";
                contents.add(Map.of(
                        "role", geminiRole,
                        "parts", List.of(Map.of("text", msg.getContent()))
                ));
            }
        }
        contents.add(Map.of(
                "role", "user",
                "parts", List.of(Map.of("text", request.getMessage().trim()))
        ));

        String reply = geminiClientService.generateContent(systemInstruction, contents, false);
        return new AiChatResponse(reply, geminiClientService.getModel());
    }

    @Override
    public ExpenseAnalysisResponse analyzeExpenses(String username, Integer month, Integer year) {
        User user = requireUser(username);
        YearMonth period = resolvePeriod(month, year);
        FinancialSnapshot snap = buildSnapshot(user, period);

        String systemInstruction = """
                You are FinSmart AI Expense Analyst.
                Analyze the user's exact backend-calculated income, expenses, savings, and category breakdown for the selected period (%s).
                If income or expenses are missing for this period, state that clearly without inventing numbers.
                Return ONLY a valid JSON object matching this schema:
                {
                  "summary": "2-3 sentence executive summary referencing %s and the user's exact INR numbers",
                  "insights": [
                    "Specific insight 1 about spending patterns or top categories for %s",
                    "Specific insight 2",
                    "Specific insight 3",
                    "Specific insight 4"
                  ]
                }
                Provide 3 to 5 concise, data-backed insights. Use INR (₹) and never invent numbers outside the provided context.
                """.formatted(snap.periodLabel, snap.periodLabel, snap.periodLabel);

        List<Map<String, Object>> contents = List.of(Map.of(
                "role", "user",
                "parts", List.of(Map.of("text", "Analyze my spending for " + snap.periodLabel + " and generate insights:\n\n" + formatFinancialContext(snap)))
        ));

        JsonNode node = generateAndParseJson(systemInstruction, contents);

        ExpenseAnalysisResponse resp = new ExpenseAnalysisResponse();
        resp.setMonth(snap.period.getMonthValue());
        resp.setYear(snap.period.getYear());
        resp.setPeriodLabel(snap.periodLabel);
        resp.setHasIncomeData(snap.hasIncomeData);
        resp.setHasExpenseData(snap.hasExpenseData);
        resp.setTotalIncome(snap.totalIncome);
        resp.setTotalExpenses(snap.totalExpenses);
        resp.setNetSavings(snap.netSavings);
        resp.setSavingsRate(snap.savingsRate);
        resp.setExpenseCount(snap.expenses.size());
        resp.setHighestSpendingCategories(snap.topCategories);
        resp.setCategoryBreakdown(snap.categoryBreakdown);
        resp.setAiSummary(node.path("summary").asText(""));

        List<String> insights = new ArrayList<>();
        JsonNode insightsNode = node.path("insights");
        if (insightsNode.isArray()) {
            for (JsonNode item : insightsNode) {
                if (item.isTextual() && !item.asText().isBlank()) {
                    insights.add(item.asText());
                }
            }
        }
        resp.setAiInsights(insights);
        return resp;
    }

    @Override
    public FinancialRecommendationsResponse getRecommendations(String username, Integer month, Integer year) {
        User user = requireUser(username);
        YearMonth period = resolvePeriod(month, year);
        FinancialSnapshot snap = buildSnapshot(user, period);

        double targetMonthlySavings = computeTargetMonthlySavings(snap);

        String systemInstruction = """
                You are FinSmart AI Financial Advisor generating personalized budget and savings recommendations for the selected period (%s).
                Use the exact backend-calculated financial numbers provided for %s. Never contradict the user's income, expenses, or target monthly savings.
                If income or expenses are missing for this period, acknowledge that clearly and tailor the recommendations accordingly.
                Return ONLY a valid JSON object matching this exact schema:
                {
                  "budgetSummary": "2-3 sentence personalized budget overview for %s based on the user's income, expenses, and savings rate",
                  "budgetSuggestions": [
                    {
                      "title": "Short recommendation title",
                      "category": "Relevant spending or budget category",
                      "suggestedAction": "Concrete budget action with INR amounts",
                      "estimatedMonthlySavings": 2500,
                      "reasoning": "Clear explanation of why this fits the user's numbers",
                      "priority": "HIGH"
                    }
                  ],
                  "savingsImprovements": [
                    {
                      "title": "Short savings improvement title",
                      "category": "Savings or expense category",
                      "suggestedAction": "Concrete way to improve monthly savings",
                      "estimatedMonthlySavings": 1500,
                      "reasoning": "Clear explanation of the impact and why it is achievable",
                      "priority": "MEDIUM"
                    }
                  ],
                  "achievableSavingsPlan": "3-4 sentence practical step-by-step plan to reach the target monthly savings amount"
                }
                Provide 3 items in budgetSuggestions and 3 items in savingsImprovements. priority must be HIGH, MEDIUM, or LOW. estimatedMonthlySavings must be a non-negative number in INR.
                """.formatted(snap.periodLabel, snap.periodLabel, snap.periodLabel);

        String prompt = String.format(
                "Generate personalized budget suggestions and achievable monthly savings recommendations for %s.\nBackend Target Monthly Savings: ₹%.2f\n\n%s",
                snap.periodLabel,
                targetMonthlySavings,
                formatFinancialContext(snap)
        );

        List<Map<String, Object>> contents = List.of(Map.of(
                "role", "user",
                "parts", List.of(Map.of("text", prompt))
        ));

        JsonNode node = generateAndParseJson(systemInstruction, contents);

        FinancialRecommendationsResponse resp = new FinancialRecommendationsResponse();
        resp.setMonth(snap.period.getMonthValue());
        resp.setYear(snap.period.getYear());
        resp.setPeriodLabel(snap.periodLabel);
        resp.setHasIncomeData(snap.hasIncomeData);
        resp.setHasExpenseData(snap.hasExpenseData);
        resp.setTotalIncome(snap.totalIncome);
        resp.setTotalExpenses(snap.totalExpenses);
        resp.setCurrentSavings(snap.netSavings);
        resp.setCurrentSavingsRate(snap.savingsRate);
        resp.setTargetMonthlySavings(targetMonthlySavings);
        resp.setBudgetSummary(node.path("budgetSummary").asText(""));
        resp.setBudgetSuggestions(parseRecommendationItems(node.path("budgetSuggestions")));
        resp.setSavingsImprovements(parseRecommendationItems(node.path("savingsImprovements")));
        resp.setAchievableSavingsPlan(node.path("achievableSavingsPlan").asText(""));
        return resp;
    }

    private double computeTargetMonthlySavings(FinancialSnapshot snap) {
        if (snap.totalIncome <= 0) {
            return 0.0;
        }
        double twentyPercentRule = snap.totalIncome * 0.20;
        double stretchFromCurrent = Math.max(0.0, snap.netSavings) + (snap.totalExpenses * 0.10);
        double target = Math.max(twentyPercentRule, Math.min(stretchFromCurrent, snap.totalIncome * 0.40));
        return round2(Math.min(target, snap.totalIncome * 0.50));
    }

    private List<RecommendationItemDTO> parseRecommendationItems(JsonNode arrayNode) {
        List<RecommendationItemDTO> items = new ArrayList<>();
        if (arrayNode != null && arrayNode.isArray()) {
            for (JsonNode n : arrayNode) {
                RecommendationItemDTO item = new RecommendationItemDTO();
                item.setTitle(n.path("title").asText("Recommendation"));
                item.setCategory(n.path("category").asText("General"));
                item.setSuggestedAction(n.path("suggestedAction").asText(""));
                item.setEstimatedMonthlySavings(Math.max(0.0, round2(n.path("estimatedMonthlySavings").asDouble(0.0))));
                item.setReasoning(n.path("reasoning").asText(""));
                String priority = n.path("priority").asText("MEDIUM").toUpperCase();
                if (!priority.equals("HIGH") && !priority.equals("MEDIUM") && !priority.equals("LOW")) {
                    priority = "MEDIUM";
                }
                item.setPriority(priority);
                items.add(item);
            }
        }
        return items;
    }

    private JsonNode generateAndParseJson(String systemInstruction, List<Map<String, Object>> contents) {
        RuntimeException lastError = null;
        for (int attempt = 0; attempt < 2; attempt++) {
            String rawJson = geminiClientService.generateContent(systemInstruction, contents, true);
            try {
                return parseJsonResponse(rawJson);
            } catch (RuntimeException ex) {
                lastError = ex;
                logger.warn("Retrying Gemini structured JSON generation after parse failure (attempt {})", attempt + 1);
            }
        }
        throw lastError != null ? lastError : new IllegalStateException("AI service returned an unexpected format. Please retry.");
    }

    private JsonNode parseJsonResponse(String raw) {
        String cleaned = raw == null ? "" : raw.trim();
        if (cleaned.startsWith("```")) {
            cleaned = cleaned.replaceFirst("^```(?:json)?\\s*", "");
            cleaned = cleaned.replaceFirst("\\s*```$", "").trim();
        }
        int firstBrace = cleaned.indexOf('{');
        int lastBrace = cleaned.lastIndexOf('}');
        if (firstBrace >= 0 && lastBrace > firstBrace) {
            cleaned = cleaned.substring(firstBrace, lastBrace + 1);
        }
        try {
            return objectMapper.readTree(cleaned);
        } catch (Exception ex) {
            logger.warn("Failed to parse JSON from Gemini response ({})", ex.getClass().getSimpleName());
            throw new IllegalStateException("AI service returned an unexpected response format. Please retry.");
        }
    }

    private double round2(double value) {
        return Math.round(value * 100.0) / 100.0;
    }
}
