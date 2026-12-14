package com.finsmart.Finsmart_Finances.dto.ai;

import java.util.List;

public class AiChatRequest {
    private String message;
    private List<AiChatMessageDTO> history;
    private Integer month;
    private Integer year;

    public AiChatRequest() {}

    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }
    public List<AiChatMessageDTO> getHistory() { return history; }
    public void setHistory(List<AiChatMessageDTO> history) { this.history = history; }
    public Integer getMonth() { return month; }
    public void setMonth(Integer month) { this.month = month; }
    public Integer getYear() { return year; }
    public void setYear(Integer year) { this.year = year; }
}
