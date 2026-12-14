package com.finsmart.Finsmart_Finances.dto.ai;

import java.util.List;

public class FinancialRecommendationsResponse {
    private int month;
    private int year;
    private String periodLabel;
    private boolean hasIncomeData;
    private boolean hasExpenseData;
    private double totalIncome;
    private double totalExpenses;
    private double currentSavings;
    private double currentSavingsRate;
    private double targetMonthlySavings;
    private String budgetSummary;
    private List<RecommendationItemDTO> budgetSuggestions;
    private List<RecommendationItemDTO> savingsImprovements;
    private String achievableSavingsPlan;

    public FinancialRecommendationsResponse() {}

    public int getMonth() { return month; }
    public void setMonth(int month) { this.month = month; }
    public int getYear() { return year; }
    public void setYear(int year) { this.year = year; }
    public String getPeriodLabel() { return periodLabel; }
    public void setPeriodLabel(String periodLabel) { this.periodLabel = periodLabel; }
    public boolean isHasIncomeData() { return hasIncomeData; }
    public void setHasIncomeData(boolean hasIncomeData) { this.hasIncomeData = hasIncomeData; }
    public boolean isHasExpenseData() { return hasExpenseData; }
    public void setHasExpenseData(boolean hasExpenseData) { this.hasExpenseData = hasExpenseData; }
    public double getTotalIncome() { return totalIncome; }
    public void setTotalIncome(double totalIncome) { this.totalIncome = totalIncome; }
    public double getTotalExpenses() { return totalExpenses; }
    public void setTotalExpenses(double totalExpenses) { this.totalExpenses = totalExpenses; }
    public double getCurrentSavings() { return currentSavings; }
    public void setCurrentSavings(double currentSavings) { this.currentSavings = currentSavings; }
    public double getCurrentSavingsRate() { return currentSavingsRate; }
    public void setCurrentSavingsRate(double currentSavingsRate) { this.currentSavingsRate = currentSavingsRate; }
    public double getTargetMonthlySavings() { return targetMonthlySavings; }
    public void setTargetMonthlySavings(double targetMonthlySavings) { this.targetMonthlySavings = targetMonthlySavings; }
    public String getBudgetSummary() { return budgetSummary; }
    public void setBudgetSummary(String budgetSummary) { this.budgetSummary = budgetSummary; }
    public List<RecommendationItemDTO> getBudgetSuggestions() { return budgetSuggestions; }
    public void setBudgetSuggestions(List<RecommendationItemDTO> budgetSuggestions) { this.budgetSuggestions = budgetSuggestions; }
    public List<RecommendationItemDTO> getSavingsImprovements() { return savingsImprovements; }
    public void setSavingsImprovements(List<RecommendationItemDTO> savingsImprovements) { this.savingsImprovements = savingsImprovements; }
    public String getAchievableSavingsPlan() { return achievableSavingsPlan; }
    public void setAchievableSavingsPlan(String achievableSavingsPlan) { this.achievableSavingsPlan = achievableSavingsPlan; }
}
