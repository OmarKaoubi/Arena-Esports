package com.gaming.stream.media;

import com.gaming.stream.entity.Replay;
import com.gaming.stream.entity.StreamSession;
import com.gaming.stream.enums.Platform;
import com.gaming.stream.enums.RecordingState;
import com.gaming.stream.media.MediaMtxClient.Timespan;
import com.gaming.stream.repository.ReplayRepository;
import com.gaming.stream.repository.StreamRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

import java.io.IOException;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** After a recorded stream has ended, turns its recording into replays, one per uninterrupted stretch of video. */
@Slf4j
@Component
@RequiredArgsConstructor
public class RecordingImporter {

    /** The media server needs a moment to close the last file. */
    private static final Duration SETTLE = Duration.ofSeconds(5);
    private static final Duration GIVE_UP_WHEN_EMPTY = Duration.ofMinutes(10);
    private static final Duration RETRY = Duration.ofSeconds(15);

    private final MediaMtxClient media;
    private final ReplayStorage storage;
    private final StreamRepository streams;
    private final ReplayRepository replays;
    private final TransactionTemplate transaction;

    private final Map<UUID, Instant> notBefore = new ConcurrentHashMap<>();

    @Scheduled(fixedDelay = 5000)
    public void importPending() {
        Instant now = Instant.now();
        for (StreamSession stream : streams.findByRecordingStateAndEndedAtBefore(
                RecordingState.PENDING, now.minus(SETTLE))) {
            if (notBefore.getOrDefault(stream.getId(), Instant.MIN).isAfter(now)) {
                continue;
            }
            try {
                importRecording(stream);
                notBefore.remove(stream.getId());
            } catch (IOException | RuntimeException e) {
                log.warn("Recording of {} not imported yet: {}", stream.getId(), e.getMessage());
                notBefore.put(stream.getId(), now.plus(RETRY));
            }
        }
    }

    void importRecording(StreamSession stream) throws IOException {
        String path = MediaPaths.ingest(stream);
        if (media.isPublishing(path)) {
            return; // still being written, the publisher is about to be disconnected
        }
        List<Timespan> spans = media.recordings(path).stream().filter(s -> s.duration() >= 1).toList();
        if (spans.isEmpty()) {
            if (stream.getEndedAt().plus(GIVE_UP_WHEN_EMPTY).isBefore(Instant.now())) {
                finish(stream.getId(), List.of(), RecordingState.NONE);
            }
            return;
        }
        storage.prepare();
        List<Replay> created = new ArrayList<>();
        try {
            for (Timespan span : spans) {
                Replay replay = replay(stream, span, spans.size() > 1 ? created.size() + 1 : 0);
                created.add(replay);
                media.download(path, span, storage.file(replay.getReplayUrl()));
            }
            finish(stream.getId(), created, RecordingState.READY);
        } catch (RuntimeException e) {
            created.forEach(r -> storage.delete(r.getReplayUrl())); // the next attempt starts over
            throw e;
        }
        log.info("Stream {}: {} replay(s) imported", stream.getId(), created.size());
        try {
            media.deleteRecordings(path);
        } catch (RuntimeException e) {
            log.warn("Imported recording of {} not removed from the media server: {}", stream.getId(), e.getMessage());
        }
    }

    private void finish(UUID streamId, List<Replay> created, RecordingState state) {
        transaction.executeWithoutResult(status -> {
            StreamSession stream = streams.findLocked(streamId).orElseThrow();
            if (stream.getRecordingState() != RecordingState.PENDING) {
                throw new IllegalStateException("already imported");
            }
            created.forEach(r -> r.setStream(stream));
            replays.saveAll(created);
            stream.setRecordingState(state);
        });
    }

    private Replay replay(StreamSession stream, Timespan span, int part) {
        String suffix = part == 0 ? "" : " (part " + part + ")";
        String title = stream.getTitle();
        Replay replay = new Replay();
        replay.setTitle(title.substring(0, Math.min(title.length(), 100 - suffix.length())) + suffix);
        replay.setPlatform(Platform.NATIVE);
        replay.setReplayUrl(storage.newName());
        replay.setRecordedAt(span.start());
        replay.setDurationSeconds((int) Math.max(1, Math.round(span.duration())));
        return replay;
    }
}
