package com.gaming.stream.service;

import com.gaming.stream.dto.StreamResponse;
import com.gaming.stream.dto.StreamSummary;
import com.gaming.stream.entity.StreamSession;
import com.gaming.stream.enums.StreamStatus;
import com.gaming.stream.media.MediaPaths;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class StreamMapper {

    private final PlatformUrlService urls;
    private final ViewerService viewers;
    private final MediaPaths media;

    public StreamResponse toResponse(StreamSession s) {
        return new StreamResponse(s.getId(), s.getStreamerId(), s.getStreamerName(), s.getTitle(), s.getDescription(),
                s.getGameCode(), s.getGameName(), s.getPlatform(), s.getStreamUrl(),
                urls.embedUrl(s.getPlatform(), s.getExternalRef()),
                urls.thumbnailUrl(s.getPlatform(), s.getExternalRef()),
                s.getStatus(), s.getStartedAt(), s.getEndedAt(), s.durationSeconds(), viewerCount(s),
                s.isNative() ? media.playback(s) : null);
    }

    public StreamSummary toSummary(StreamSession s) {
        return new StreamSummary(s.getId(), s.getStreamerId(), s.getStreamerName(), s.getTitle(),
                s.getGameCode(), s.getGameName(), s.getPlatform(),
                urls.thumbnailUrl(s.getPlatform(), s.getExternalRef()),
                s.getStatus(), s.getStartedAt(), s.getEndedAt(), s.durationSeconds(), viewerCount(s));
    }

    private long viewerCount(StreamSession s) {
        return s.getStatus() == StreamStatus.LIVE ? viewers.count(s.getId()) : 0;
    }
}
