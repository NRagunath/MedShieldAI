package com.medshield.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ChatRequest {
    private List<ChatMessage> messages;
    private String sessionId;
    private String language;
    private String detailLevel; // SIMPLE, DETAILED
    private String locationContext;
}
