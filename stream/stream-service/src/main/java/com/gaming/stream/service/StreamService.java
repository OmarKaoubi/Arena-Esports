package com.gaming.stream.service;

import com.gaming.stream.dto.*;
import com.gaming.stream.entity.StreamSession;
import com.gaming.stream.enums.StreamStatus;
import com.gaming.stream.exception.ApiException;
import com.gaming.stream.messaging.publisher.OutboxWriter;
import com.gaming.stream.repository.StreamRepository;
import com.gaming.stream.security.CurrentUser;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.*;

@Service
@Transactional
@RequiredArgsConstructor
public class StreamService {

    private final StreamRepository streams;
    private final StreamMapper mapper;
    private final PlatformUrlService urls;
    private final OutboxWriter outbox;
    private final ApplicationEventPublisher events;

    public StreamResponse create(StreamRequest request, CurrentUser user) {
        StreamSession stream = new StreamSession();
        stream.setStreamerId(user.id());
        stream.setStreamerName(user.name());
        apply(stream, request);
        return mapper.toResponse(streams.save(stream));
    }

    public StreamResponse update(UUID id, StreamRequest request, CurrentUser user) {
        StreamSession stream = owned(id, user);
        if (stream.getStatus() != StreamStatus.CREATED
                && (request.platform() != stream.getPlatform()
                || !request.streamUrl().trim().equals(stream.getStreamUrl()))) {
            throw ApiException.conflict("Platform and URL can only change before the stream starts");
        }
        apply(stream, request);
        return mapper.toResponse(stream);
    }

    public StreamResponse start(UUID id, CurrentUser user) {
        StreamSession stream = owned(id, user);
        if (stream.getStatus() != StreamStatus.CREATED) {
            throw ApiException.conflict("Only a new stream can be started");
        }
        if (streams.existsByStreamerIdAndStatus(stream.getStreamerId(), StreamStatus.LIVE)) {
            throw ApiException.conflict("This streamer already has a live stream");
        }
        stream.setStatus(StreamStatus.LIVE);
        stream.setStartedAt(Instant.now());
        outbox.started(stream);
        events.publishEvent(new StatusChanged(id, StreamStatus.LIVE));
        return mapper.toResponse(stream);
    }

    public StreamResponse stop(UUID id, CurrentUser user) {
        StreamSession stream = owned(id, user);
        if (stream.getStatus() != StreamStatus.LIVE) {
            throw ApiException.conflict("Stream is not live");
        }
        end(stream);
        return mapper.toResponse(stream);
    }

    /** Admin soft delete. A live stream is ended first so consumers are told. */
    public void delete(UUID id) {
        StreamSession stream = find(id);
        if (stream.getStatus() == StreamStatus.LIVE) {
            end(stream);
        }
        stream.setDeletedAt(Instant.now());
    }

    @Transactional(readOnly = true)
    public StreamResponse get(UUID id) {
        return mapper.toResponse(find(id));
    }

    @Transactional(readOnly = true)
    public PageResponse<StreamResponse> mine(CurrentUser user, int page, int size) {
        Page<StreamSession> result = streams.findByStreamerIdAndDeletedAtIsNull(user.id(), pageable(page, size));
        return response(result, result.getContent().stream().map(mapper::toResponse).toList());
    }

    @Transactional(readOnly = true)
    public PageResponse<StreamResponse> adminList(int page, int size) {
        Page<StreamSession> result = streams.findAll(pageable(page, size));
        return response(result, result.getContent().stream().map(mapper::toResponse).toList());
    }

    @Transactional(readOnly = true)
    public PageResponse<StreamSummary> list(StreamStatus status, String gameCode, String q, String sort,
                                            int page, int size) {
        Specification<StreamSession> spec = publicFilter(status, gameCode, q);
        PageRequest pageable = pageable(page, size);
        if (sort == null || "recent".equals(sort)) {
            Page<StreamSession> result = streams.findAll(spec, pageable);
            return response(result, result.getContent().stream().map(mapper::toSummary).toList());
        }
        if (!"viewers".equals(sort)) {
            throw ApiException.badRequest("sort must be 'recent' or 'viewers'");
        }
        // Counts live in Redis, so this sort happens in memory. Fine at project scale.
        List<StreamSummary> all = streams.findAll(spec).stream().map(mapper::toSummary)
                .sorted(Comparator.comparingLong(StreamSummary::viewerCount).reversed()).toList();
        int from = (int) Math.min((long) pageable.getPageNumber() * pageable.getPageSize(), all.size());
        int to = Math.min(from + pageable.getPageSize(), all.size());
        int totalPages = (int) Math.ceil((double) all.size() / pageable.getPageSize());
        return new PageResponse<>(all.subList(from, to), pageable.getPageNumber(), pageable.getPageSize(),
                all.size(), totalPages);
    }

    private Specification<StreamSession> publicFilter(StreamStatus status, String gameCode, String q) {
        return (root, query, cb) -> {
            List<Predicate> where = new ArrayList<>();
            where.add(cb.isNull(root.get("deletedAt")));
            if (status != null) {
                where.add(cb.equal(root.get("status"), status));
            }
            if (gameCode != null && !gameCode.isBlank()) {
                where.add(cb.equal(root.get("gameCode"), gameCode));
            }
            if (q != null && !q.isBlank()) {
                String like = "%" + q.trim().toLowerCase(Locale.ROOT) + "%";
                where.add(cb.or(cb.like(cb.lower(root.get("title")), like),
                        cb.like(cb.lower(root.get("streamerName")), like)));
            }
            return cb.and(where.toArray(Predicate[]::new));
        };
    }

    private void end(StreamSession stream) {
        stream.setStatus(StreamStatus.ENDED);
        stream.setEndedAt(Instant.now());
        outbox.ended(stream);
        events.publishEvent(new StatusChanged(stream.getId(), StreamStatus.ENDED));
    }

    private void apply(StreamSession stream, StreamRequest request) {
        stream.setTitle(request.title().trim());
        stream.setDescription(request.description());
        stream.setGameCode(request.gameCode());
        stream.setGameName(request.gameName().trim());
        stream.setPlatform(request.platform());
        stream.setStreamUrl(request.streamUrl().trim());
        stream.setExternalRef(urls.streamRef(request.platform(), request.streamUrl()));
    }

    private StreamSession find(UUID id) {
        return streams.findByIdAndDeletedAtIsNull(id).orElseThrow(() -> ApiException.notFound("Stream"));
    }

    private StreamSession owned(UUID id, CurrentUser user) {
        StreamSession stream = find(id);
        if (!user.admin() && !stream.getStreamerId().equals(user.id())) {
            throw ApiException.forbidden("This stream belongs to another player");
        }
        return stream;
    }

    private PageRequest pageable(int page, int size) {
        if (page < 0 || size < 1 || size > 50) {
            throw ApiException.badRequest("page must be 0 or more and size between 1 and 50");
        }
        return PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
    }

    private <T> PageResponse<T> response(Page<?> page, List<T> items) {
        return new PageResponse<>(items, page.getNumber(), page.getSize(), page.getTotalElements(),
                page.getTotalPages());
    }
}
