package com.gaming.stream.enums;

public enum RecordingState {
    /** The stream ended and its recording still has to be imported */
    PENDING,
    /** The replays exist */
    READY,
    /** Nothing usable was recorded */
    NONE
}
