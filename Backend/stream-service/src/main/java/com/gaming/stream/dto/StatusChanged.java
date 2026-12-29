package com.gaming.stream.dto;

import com.gaming.stream.enums.StreamStatus;

import java.util.UUID;

public record StatusChanged(UUID streamId, StreamStatus status) {
}
