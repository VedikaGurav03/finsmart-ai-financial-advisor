package com.finsmart.Finsmart_Finances.dto.ai;

import java.util.List;

public class ExpenseAnalysisResponse {
    private int month;
    private int year;
    private String periodLabel;
    private boolean hasIncomeData;
    private boolean hasExpenseData;
    private double totalIncome;
    private double totalExpenses;
    private double netSavings;
    private double savingsRate;
    private int expenseCount;
    private List<CategorySpendingDTO> highestSpendingCategories;
    private List<CategorySpendingDTO> categoryBreakdown;
    private String aiSummary;
    private List<String> aiInsights;

    public ExpenseAnalysisResponse() {}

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
    public double getNetSavings() { return netSavings; }
    public void setNetSavings(double netSavings) { this.netSavings = netSavings; }
    public double getSavingsRate() { return savingsRate; }
    public void setSavingsRate(double savingsRate) { this.savingsRate = savingsRate; }
    public int getExpenseCount() { return expenseCount; }
    public void setExpenseCount(int expenseCount) { this.expenseCount = expenseCount; }
    public List<CategorySpendingDTO> getHighestSpendingCategories() { return highestSpendingCategories; }
    public void setHighestSpendingCategories(List<CategorySpendingDTO> highestSpendingCategories) { this.highestSpendingCategories = highestSpendingCategories; }
    public List<CategorySpendingDTO> getCategoryBreakdown() { return categoryBreakdown; }
    public void setCategoryBreakdown(List<CategorySpendingDTO> categoryBreakdown) { this.categoryBreakdown = categoryBreakdown; }
    public String getAiSummary() { return aiSummary; }
    public void setAiSummary(String aiSummary) { this.aiSummary = aiSummary; }
    public List<String> getAiInsights() { return aiInsights; }
    public void setAiInsights(List<String> aiInsights) { this.aiInsights = aiInsights; }
}
