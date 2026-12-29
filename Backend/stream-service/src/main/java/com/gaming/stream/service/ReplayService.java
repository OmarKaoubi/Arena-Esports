package com.gaming.stream.service;

import com.gaming.stream.dto.ReplayRequest;
import com.gaming.stream.dto.ReplayResponse;
import com.gaming.stream.entity.Replay;
import com.gaming.stream.entity.StreamSession;
import com.gaming.stream.enums.Platform;
import com.gaming.stream.enums.StreamStatus;
import com.gaming.stream.exception.ApiException;
import com.gaming.stream.media.ReplayStorage;
import com.gaming.stream.repository.ReplayRepository;
import com.gaming.stream.repository.StreamRepository;
import com.gaming.stream.security.CurrentUser;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;

@Service
@Transactional
@RequiredArgsConstructor
public class ReplayService {

    private final ReplayRepository replays;
    private final StreamRepository streams;
    private final PlatformUrlService urls;
    private final ReplayStorage storage;

    public ReplayResponse add(UUID streamId, ReplayRequest request, CurrentUser user) {
        StreamSession stream = find(streamId);
        checkOwner(stream, user);
        if (stream.getStatus() != StreamStatus.ENDED) {
            throw ApiException.conflict("Replays can only be added after the stream ended");
        }
        Replay replay = new Replay();
        replay.setStream(stream);
        apply(replay, request);
        return toResponse(replays.save(replay));
    }

    @Transactional(readOnly = true)
    public List<ReplayResponse> list(UUID streamId) {
        find(streamId);
        return replays.findByStreamIdOrderByCreatedAtDesc(streamId).stream().map(this::toResponse).toList();
    }

    public ReplayResponse update(UUID replayId, ReplayRequest request, CurrentUser user) {
        Replay replay = editable(replayId, user);
        if (replay.getPlatform() == Platform.NATIVE) {
            // The video is our own file, so only its title can change
            if (request.platform() != Platform.NATIVE) {
                throw ApiException.conflict("A recorded replay cannot point to another platform");
            }
            replay.setTitle(request.title().trim());
            return toResponse(replay);
        }
        apply(replay, request);
        return toResponse(replay);
    }

    public void delete(UUID replayId, CurrentUser user) {
        Replay replay = editable(replayId, user);
        replays.delete(replay);
        if (replay.getPlatform() == Platform.NATIVE) {
            replays.flush();
            storage.delete(replay.getReplayUrl());
        }
    }

    /** The video of a native replay. */
    @Transactional(readOnly = true)
    public Path video(UUID replayId) {
        return replays.findById(replayId)
                .filter(r -> r.getPlatform() == Platform.NATIVE && r.getStream().getDeletedAt() == null)
                .map(r -> storage.file(r.getReplayUrl()))
                .filter(Files::isRegularFile)
                .orElseThrow(() -> ApiException.notFound("Replay video"));
    }

    private Replay editable(UUID id, CurrentUser user) {
        Replay replay = replays.findById(id).orElseThrow(() -> ApiException.notFound("Replay"));
        if (replay.getStream().getDeletedAt() != null) {
            throw ApiException.notFound("Replay");
        }
        checkOwner(replay.getStream(), user);
        return replay;
    }

    private void apply(Replay replay, ReplayRequest request) {
        urls.checkReplayUrl(request.platform(), request.replayUrl());
        urls.checkThumbnailUrl(request.thumbnailUrl());
        replay.setTitle(request.title().trim());
        replay.setReplayUrl(request.replayUrl().trim());
        replay.setPlatform(request.platform());
        replay.setThumbnailUrl(request.thumbnailUrl());
        replay.setDurationSeconds(request.durationSeconds());
    }

    private void checkOwner(StreamSession stream, CurrentUser user) {
        if (!user.admin() && !stream.getStreamerId().equals(user.id())) {
            throw ApiException.forbidden("This stream belongs to another player");
        }
    }

    private StreamSession find(UUID id) {
        return streams.findByIdAndDeletedAtIsNull(id).orElseThrow(() -> ApiException.notFound("Stream"));
    }

    private ReplayResponse toResponse(Replay r) {
        return new ReplayResponse(r.getId(), r.getStream().getId(), r.getTitle(),
                r.getPlatform() == Platform.NATIVE ? "/api/replays/" + r.getId() + "/video" : r.getReplayUrl(), r.getPlatform(),
                r.getThumbnailUrl(), r.getDurationSeconds(), r.getCreatedAt());
    }
}
