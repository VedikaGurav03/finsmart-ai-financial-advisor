package com.finsmart.Finsmart_Finances.dto.ai;

public class RecommendationItemDTO {
    private String title;
    private String category;
    private String suggestedAction;
    private double estimatedMonthlySavings;
    private String reasoning;
    private String priority;

    public RecommendationItemDTO() {}

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public String getSuggestedAction() { return suggestedAction; }
    public void setSuggestedAction(String suggestedAction) { this.suggestedAction = suggestedAction; }
    public double getEstimatedMonthlySavings() { return estimatedMonthlySavings; }
    public void setEstimatedMonthlySavings(double estimatedMonthlySavings) { this.estimatedMonthlySavings = estimatedMonthlySavings; }
    public String getReasoning() { return reasoning; }
    public void setReasoning(String reasoning) { this.reasoning = reasoning; }
    public String getPriority() { return priority; }
    public void setPriority(String priority) { this.priority = priority; }
}
