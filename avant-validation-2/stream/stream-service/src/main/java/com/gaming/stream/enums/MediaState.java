package com.gaming.stream.enums;

/** Whether video is really arriving for a native stream. The lifecycle itself stays in {@link StreamStatus}. */
public enum MediaState {
    /** Created, OBS has never connected */
    WAITING,
    /** The media server is receiving video */
    ONLINE,
    /** OBS dropped out while live and still has time to come back */
    INTERRUPTED,
    /** The stream is over */
    OFFLINE
}
