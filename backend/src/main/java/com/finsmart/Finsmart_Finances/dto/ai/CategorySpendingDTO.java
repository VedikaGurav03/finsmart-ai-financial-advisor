package com.finsmart.Finsmart_Finances.dto.ai;

public class CategorySpendingDTO {
    private String category;
    private double amount;
    private double percentage;
    private int transactionCount;

    public CategorySpendingDTO() {}

    public CategorySpendingDTO(String category, double amount, double percentage, int transactionCount) {
        this.category = category;
        this.amount = amount;
        this.percentage = percentage;
        this.transactionCount = transactionCount;
    }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public double getAmount() { return amount; }
    public void setAmount(double amount) { this.amount = amount; }
    public double getPercentage() { return percentage; }
    public void setPercentage(double percentage) { this.percentage = percentage; }
    public int getTransactionCount() { return transactionCount; }
    public void setTransactionCount(int transactionCount) { this.transactionCount = transactionCount; }
}
