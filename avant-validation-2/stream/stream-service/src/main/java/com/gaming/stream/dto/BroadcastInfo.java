package com.gaming.stream.dto;

import com.gaming.stream.enums.MediaState;
import com.gaming.stream.enums.StreamStatus;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * OBS settings, for the owner of the stream only.
 *
 * @param streamKey what to paste into OBS. Present only when a key has just been generated: it is not stored
 */
public record BroadcastInfo(UUID streamId, StreamStatus status, MediaState mediaState, String serverUrl,
                            String streamPath, String streamKey, Instant keyCreatedAt, boolean recordingEnabled,
                            Instant interruptedAt, long reconnectGraceSeconds, List<String> instructions) {

    @Override
    public String toString() {
        return "BroadcastInfo[streamId=" + streamId + ", status=" + status + "]"; // keeps the key out of logs
    }
}
