package com.finsmart.Finsmart_Finances.dto.ai;

import java.time.Instant;

public class AiChatResponse {
    private String reply;
    private String model;
    private String timestamp;

    public AiChatResponse() {}

    public AiChatResponse(String reply, String model) {
        this.reply = reply;
        this.model = model;
        this.timestamp = Instant.now().toString();
    }

    public String getReply() { return reply; }
    public void setReply(String reply) { this.reply = reply; }
    public String getModel() { return model; }
    public void setModel(String model) { this.model = model; }
    public String getTimestamp() { return timestamp; }
    public void setTimestamp(String timestamp) { this.timestamp = timestamp; }
}
