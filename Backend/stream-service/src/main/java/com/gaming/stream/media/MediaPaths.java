package com.gaming.stream.media;

import com.gaming.stream.config.MediaProperties;
import com.gaming.stream.dto.PlaybackInfo;
import com.gaming.stream.entity.StreamSession;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** The only place that builds or reads media server paths. The same patterns are in infra/mediamtx/mediamtx.yml. */
@Component
@RequiredArgsConstructor
public class MediaPaths {

    public enum Kind {
        /** What OBS sends */
        LIVE,
        /** What OBS sends when the stream is recorded */
        RECORD,
        /** The same video with Opus audio, made by the media server itself */
        WEBRTC
    }

    public record MediaPath(Kind kind, UUID streamId) {
    }

    private static final Pattern PATH = Pattern.compile(
            "^(live|record|webrtc)/([0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12})$");

    private final MediaProperties properties;

    public static Optional<MediaPath> parse(String path) {
        Matcher m = PATH.matcher(path == null ? "" : path);
        return m.matches()
                ? Optional.of(new MediaPath(Kind.valueOf(m.group(1).toUpperCase(Locale.ROOT)), UUID.fromString(m.group(2))))
                : Optional.empty();
    }

    public static Kind ingestKind(StreamSession stream) {
        return stream.isRecordingEnabled() ? Kind.RECORD : Kind.LIVE;
    }

    /** The path OBS publishes to. */
    public static String ingest(StreamSession stream) {
        return folder(stream) + "/" + stream.getId();
    }

    /** The "Server" field of OBS. The stream id is the start of the stream key. */
    public String serverUrl(StreamSession stream) {
        return properties.rtmpUrl() + "/" + folder(stream);
    }

    public PlaybackInfo playback(StreamSession stream) {
        return new PlaybackInfo(
                properties.webrtcUrl() + "/webrtc/" + stream.getId() + "/whep",
                properties.hlsUrl() + "/" + ingest(stream) + "/index.m3u8",
                stream.getMediaState(), stream.isRecordingEnabled());
    }

    private static String folder(StreamSession stream) {
        return ingestKind(stream).name().toLowerCase(Locale.ROOT);
    }
}
