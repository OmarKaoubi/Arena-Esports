package com.gaming.stream.media;

import com.gaming.stream.config.MediaProperties;
import com.gaming.stream.entity.StreamSession;
import com.gaming.stream.enums.StreamStatus;
import com.gaming.stream.media.MediaPaths.Kind;
import com.gaming.stream.media.MediaPaths.MediaPath;
import com.gaming.stream.repository.StreamRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Set;

/** Decides every action on the media server. Whatever is not listed here is refused. */
@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class MediaAuthService {

    private static final Set<String> LOOPBACK = Set.of("127.0.0.1", "::1");

    private final StreamRepository streams;
    private final BroadcastService broadcasts;
    private final MediaProperties properties;
    private final AccountStatus accounts;

    public boolean isAllowed(MediaAuthRequest request) {
        return switch (request.action() == null ? "" : request.action()) {
            case "publish" -> MediaPaths.parse(request.path()).filter(p -> mayPublish(p, request)).isPresent();
            case "read" -> MediaPaths.parse(request.path()).filter(p -> mayRead(p, request)).isPresent();
            case "api", "playback" -> isThisService(request);
            default -> false;
        };
    }

    private boolean mayPublish(MediaPath path, MediaAuthRequest request) {
        if (path.kind() == Kind.WEBRTC) {
            return isAudioRelay(request);
        }
        if (!"rtmp".equals(request.protocol()) && !"rtmps".equals(request.protocol())) {
            return false;
        }
        StreamSession stream = find(path);
        return stream != null
                && stream.getStatus() != StreamStatus.ENDED
                && MediaPaths.ingestKind(stream) == path.kind()
                && broadcasts.isValidKey(stream, request.password())
                && !streams.existsByStreamerIdAndStatusAndIdNot(
                        stream.getStreamerId(), StreamStatus.LIVE, stream.getId())
                && !accounts.isBlocked(stream.getStreamerId());
    }

    /** Streams are public, as on the watch page, but only while they are live. */
    private boolean mayRead(MediaPath path, MediaAuthRequest request) {
        if (isAudioRelay(request)) {
            return path.kind() != Kind.WEBRTC;
        }
        String expected = path.kind() == Kind.WEBRTC ? "webrtc" : "hls";
        if (!expected.equals(request.protocol())) {
            return false;
        }
        StreamSession stream = find(path);
        return stream != null && stream.getStatus() == StreamStatus.LIVE;
    }

    /**
     * The AAC to Opus relay runs inside the media server's container. RTSP listens on that container's loopback
     * interface only, so nothing outside it can look like this.
     */
    private boolean isAudioRelay(MediaAuthRequest request) {
        return "rtsp".equals(request.protocol()) && request.ip() != null && LOOPBACK.contains(request.ip());
    }

    private boolean isThisService(MediaAuthRequest request) {
        return MediaProperties.INTERNAL_USER.equals(request.user()) && request.password() != null
                && MessageDigest.isEqual(request.password().getBytes(StandardCharsets.UTF_8),
                        properties.internalSecret().getBytes(StandardCharsets.UTF_8));
    }

    private StreamSession find(MediaPath path) {
        return streams.findByIdAndDeletedAtIsNull(path.streamId()).filter(StreamSession::isNative).orElse(null);
    }
}
