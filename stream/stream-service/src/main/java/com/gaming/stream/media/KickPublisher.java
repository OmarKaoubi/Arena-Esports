package com.gaming.stream.media;

import java.util.UUID;

/** Raised when OBS must be disconnected: the stream ended or its key changed. Handled after the commit. */
public record KickPublisher(UUID streamId, String path) {
}
