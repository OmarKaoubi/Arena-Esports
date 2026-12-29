package com.gaming.stream.media;

/** The payload MediaMTX v1.23 sends for every action. Its "query" is left out on purpose: it repeats the key. */
public record MediaAuthRequest(String user, String password, String ip, String action, String path,
                               String protocol) {

    @Override
    public String toString() {
        return "MediaAuthRequest[action=" + action + ", path=" + path + ", protocol=" + protocol + "]";
    }
}
