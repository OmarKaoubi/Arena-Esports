package com.gaming.stream.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonUnwrapped;

/** The usual stream fields, plus "broadcast" for a native stream. */
public record StreamCreated(@JsonUnwrapped StreamResponse stream,
                            @JsonInclude(JsonInclude.Include.NON_NULL) BroadcastInfo broadcast) {
}
