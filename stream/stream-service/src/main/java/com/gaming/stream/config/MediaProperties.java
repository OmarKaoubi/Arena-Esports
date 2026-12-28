package com.gaming.stream.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

import java.time.Duration;

/**
 * Native broadcasting.
 *
 * @param rtmpUrl         address creators type into OBS, without a path
 * @param webrtcUrl       address of WebRTC playback, as browsers see it
 * @param hlsUrl          address of HLS playback, as browsers see it
 * @param apiUrl          MediaMTX Control API, as this service sees it. Never public
 * @param playbackUrl     MediaMTX recording server, as this service sees it. Never public
 * @param internalSecret  shared by this service and MediaMTX, in both directions
 * @param reconnectGrace  how long a live stream waits for OBS to come back before it ends
 * @param replayDir       where imported recordings are stored
 */
@ConfigurationProperties(prefix = "app.media")
public record MediaProperties(String rtmpUrl, String webrtcUrl, String hlsUrl, String apiUrl, String playbackUrl,
                              String internalSecret, @DefaultValue("60s") Duration reconnectGrace,
                              String replayDir) {

    public static final String INTERNAL_USER = "mediamtx";

    public MediaProperties {
        if (internalSecret == null || internalSecret.length() < 16) {
            throw new IllegalArgumentException("app.media.internal-secret needs at least 16 characters");
        }
    }

    @Override
    public String toString() {
        return "MediaProperties[rtmpUrl=" + rtmpUrl + ", apiUrl=" + apiUrl + "]"; // keeps the secret out of logs
    }
}
