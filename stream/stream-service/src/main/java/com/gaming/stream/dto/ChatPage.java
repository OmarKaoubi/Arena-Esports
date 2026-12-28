package com.gaming.stream.dto;

import java.util.List;

public record ChatPage(List<ChatMessageResponse> items, Long nextBefore) {
}
