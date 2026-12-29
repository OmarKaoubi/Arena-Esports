package com.gaming.stream.dto;

import java.util.UUID;

public record ViewerCount(UUID streamId, long count) {
}
