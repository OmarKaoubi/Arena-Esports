package com.gaming.stream.dto;

import java.time.Instant;

public record ChatMessageResponse(Long id, String senderName, String content, Instant sentAt) {
}
