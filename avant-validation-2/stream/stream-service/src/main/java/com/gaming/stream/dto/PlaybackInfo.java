package com.gaming.stream.dto;

import com.gaming.stream.enums.MediaState;

/** What a viewer's browser needs to play a native stream. Contains nothing secret. */
public record PlaybackInfo(String webrtcUrl, String hlsUrl, MediaState mediaState, boolean recordingEnabled) {
}
