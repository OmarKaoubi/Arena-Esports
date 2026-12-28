package com.gaming.stream.media;

import com.gaming.stream.config.MediaProperties;
import com.gaming.stream.dto.BroadcastInfo;
import com.gaming.stream.entity.StreamCredential;
import com.gaming.stream.entity.StreamSession;
import com.gaming.stream.enums.StreamStatus;
import com.gaming.stream.exception.ApiException;
import com.gaming.stream.repository.StreamCredentialRepository;
import com.gaming.stream.repository.StreamRepository;
import com.gaming.stream.security.CurrentUser;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;

/** Publishing keys and OBS settings of native streams. */
@Service
@Transactional
@RequiredArgsConstructor
public class BroadcastService {

    private static final SecureRandom RANDOM = new SecureRandom();

    private final StreamRepository streams;
    private final StreamCredentialRepository credentials;
    private final MediaPaths paths;
    private final MediaProperties properties;
    private final ApplicationEventPublisher events;

    /** Creates the key, replacing any earlier one. This is the only moment the key itself exists here. */
    public BroadcastInfo issue(StreamSession stream) {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        String secret = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        StreamCredential credential = credentials.findById(stream.getId()).orElseGet(StreamCredential::new);
        credential.setStreamId(stream.getId());
        credential.setOwnerId(stream.getStreamerId());
        credential.setKeyHash(hash(secret));
        credential.setCreatedAt(Instant.now());
        credentials.save(credential);
        // MediaMTX reads the password from the RTMP query string, so the whole of it fits in the OBS key field
        return describe(stream, credential, stream.getId() + "?pass=" + secret);
    }

    @Transactional(readOnly = true)
    public BroadcastInfo get(UUID streamId, CurrentUser user) {
        StreamSession stream = owned(streamId, user);
        return describe(stream, credentials.findById(streamId).orElse(null), null);
    }

    /** The old key stops working at once, and whoever is using it is disconnected. */
    public BroadcastInfo regenerate(UUID streamId, CurrentUser user) {
        StreamSession stream = owned(streamId, user);
        if (stream.getStatus() == StreamStatus.ENDED) {
            throw ApiException.conflict("This stream has ended. Create a new one to broadcast again");
        }
        BroadcastInfo info = issue(stream);
        events.publishEvent(new KickPublisher(streamId, MediaPaths.ingest(stream)));
        return info;
    }

    @Transactional(readOnly = true)
    public boolean isValidKey(StreamSession stream, String secret) {
        if (secret == null || secret.isEmpty()) {
            return false;
        }
        return credentials.findById(stream.getId())
                .filter(c -> c.getOwnerId().equals(stream.getStreamerId()))
                .filter(c -> MessageDigest.isEqual(ascii(c.getKeyHash()), ascii(hash(secret))))
                .isPresent();
    }

    /** A fast hash is enough: the key has 256 random bits, so there is nothing to guess. */
    static String hash(String secret) {
        try {
            return HexFormat.of().formatHex(
                    MessageDigest.getInstance("SHA-256").digest(secret.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    private static byte[] ascii(String value) {
        return value.getBytes(StandardCharsets.US_ASCII);
    }

    /** Owner only. Admins can end or delete a stream, but nobody else gets to broadcast in the owner's name. */
    private StreamSession owned(UUID id, CurrentUser user) {
        StreamSession stream = streams.findByIdAndDeletedAtIsNull(id).orElseThrow(() -> ApiException.notFound("Stream"));
        if (!stream.getStreamerId().equals(user.id())) {
            throw ApiException.forbidden("This stream belongs to another player");
        }
        if (!stream.isNative()) {
            throw ApiException.conflict("This stream is broadcast on an external platform");
        }
        return stream;
    }

    private BroadcastInfo describe(StreamSession stream, StreamCredential credential, String key) {
        String server = paths.serverUrl(stream);
        return new BroadcastInfo(stream.getId(), stream.getStatus(), stream.getMediaState(), server,
                MediaPaths.ingest(stream), key, credential == null ? null : credential.getCreatedAt(),
                stream.isRecordingEnabled(), stream.getInterruptedAt(), properties.reconnectGrace().toSeconds(),
                List.of("In OBS, open Settings, then Stream, and choose the service “Custom...”.",
                        "Server: " + server,
                        "Stream key: paste your key. Leave “Use authentication” off.",
                        "In Settings, Output, choose Advanced mode, an H.264 encoder, a keyframe interval of 1 or 2 s, "
                                + "and 0 B-frames (with x264, the zerolatency tune).",
                        "Press “Start Streaming”. The stream goes live here once video arrives."));
    }
}
