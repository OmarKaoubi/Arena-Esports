package com.gaming.stream.dto;

import com.gaming.stream.enums.MediaState;
import com.gaming.stream.enums.StreamStatus;

import java.util.UUID;

/** Sent on the status topic when the video of a live native stream drops out or comes back. */
public record MediaChanged(UUID streamId, StreamStatus status, MediaState mediaState) {
}
