package com.gaming.stream.media;

import com.gaming.stream.config.MediaProperties;
import com.gaming.stream.entity.StreamSession;
import com.gaming.stream.enums.MediaState;
import com.gaming.stream.enums.Platform;
import com.gaming.stream.enums.StreamStatus;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

public final class MediaTestData {

    public static final String SECRET = "test-internal-secret";
    public static final MediaProperties PROPERTIES = new MediaProperties("rtmp://media.test:1935",
            "http://media.test:8889", "http://media.test:8888", "http://media.test:9997", "http://media.test:9996",
            SECRET, Duration.ofSeconds(60), "target/test-replays");

    private MediaTestData() {
    }

    public static StreamSession nativeStream(UUID owner) {
        StreamSession s = new StreamSession();
        s.setId(UUID.randomUUID());
        s.setStreamerId(owner);
        s.setStreamerName("neo");
        s.setTitle("Ranked");
        s.setGameCode("valorant");
        s.setGameName("Valorant");
        s.setPlatform(Platform.NATIVE);
        s.setMediaState(MediaState.WAITING);
        return s;
    }

    public static StreamSession live(StreamSession s) {
        s.setStatus(StreamStatus.LIVE);
        s.setMediaState(MediaState.ONLINE);
        s.setStartedAt(Instant.now().minusSeconds(600));
        return s;
    }
}
