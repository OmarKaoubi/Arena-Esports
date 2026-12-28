package com.gaming.stream.dto;

/** Sent on the chat topic when a moderator hides a message. */
public record ChatDeleted(Long id, boolean deleted) {
}
