package com.gaming.stream.media;

import com.gaming.stream.config.MediaProperties;
import com.gaming.stream.entity.StreamSession;
import com.gaming.stream.exception.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.io.IOException;
import java.io.InputStream;
import java.net.http.HttpClient;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** The private side of MediaMTX v1.23: its Control API and its recordings. */
@Component
public class MediaMtxClient {

    record Source(String type, String id) {
    }

    record MediaPathStatus(String name, boolean online, Source source) {
    }

    record PathPage(int pageCount, List<MediaPathStatus> items) {
    }

    record Segment(String start) {
    }

    record SegmentList(List<Segment> segments) {
    }

    /** A stretch of recorded video without interruption. */
    public record Timespan(String start, double duration) {
    }

    private final RestClient api;
    private final RestClient playback;

    public MediaMtxClient(MediaProperties properties) {
        this.api = client(properties.apiUrl(), properties.internalSecret(), Duration.ofSeconds(4));
        // Building an MP4 out of a long recording takes a while before the first byte
        this.playback = client(properties.playbackUrl(), properties.internalSecret(), Duration.ofMinutes(5));
    }

    private static RestClient client(String url, String secret, Duration readTimeout) {
        var factory = new JdkClientHttpRequestFactory(
                HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(2)).build());
        factory.setReadTimeout(readTimeout);
        return RestClient.builder().baseUrl(url).requestFactory(factory)
                .defaultHeaders(h -> h.setBasicAuth(MediaProperties.INTERNAL_USER, secret)).build();
    }

    /** Paths a creator is sending video to right now. */
    public Set<String> publishing() {
        Set<String> online = new HashSet<>();
        PathPage page;
        int index = 0;
        do {
            page = api.get().uri("/v3/paths/list?itemsPerPage=500&page={p}", index).retrieve().body(PathPage.class);
            page.items().stream().filter(MediaPathStatus::online).map(MediaPathStatus::name).forEach(online::add);
        } while (++index < page.pageCount());
        return online;
    }

    public boolean isPublishing(String path) {
        MediaPathStatus status = status(path);
        return status != null && status.online();
    }

    /** For a user waiting on the answer: an unreachable media server becomes a readable error. */
    public boolean isPublishing(StreamSession stream) {
        try {
            return isPublishing(MediaPaths.ingest(stream));
        } catch (RestClientException e) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "The media server is not responding");
        }
    }

    /** Disconnects whoever publishes to this path. Does nothing when nobody does. */
    public void kick(String path) {
        MediaPathStatus status = status(path);
        if (status == null || status.source() == null) {
            return;
        }
        String protocol = switch (status.source().type()) {
            case "rtmpConn" -> "rtmp";
            case "rtmpsConn" -> "rtmps";
            default -> throw new IllegalStateException("Unexpected publisher type " + status.source().type());
        };
        try {
            api.post().uri("/v3/" + protocol + "/conns/kick/{id}", status.source().id()).retrieve().toBodilessEntity();
        } catch (HttpClientErrorException.NotFound e) {
            // it left in the meantime
        }
    }

    public List<Timespan> recordings(String path) {
        try {
            return List.of(playback.get().uri("/list?path={path}", path).retrieve().body(Timespan[].class));
        } catch (HttpClientErrorException.NotFound e) {
            return List.of();
        }
    }

    /** Writes one timespan as an ordinary MP4, which browsers can seek in. */
    public void download(String path, Timespan span, Path target) {
        playback.get().uri("/get?path={path}&start={start}&duration={duration}&format=mp4",
                        path, span.start(), span.duration())
                .exchange((request, response) -> {
                    if (!response.getStatusCode().is2xxSuccessful()) {
                        throw new IOException("Recording server answered " + response.getStatusCode());
                    }
                    try (InputStream body = response.getBody()) {
                        return Files.copy(body, target);
                    }
                });
    }

    /** Frees the media server's copy of a recording. */
    public void deleteRecordings(String path) {
        SegmentList found;
        try {
            found = api.get().uri("/v3/recordings/get/" + path).retrieve().body(SegmentList.class);
        } catch (HttpClientErrorException.NotFound e) {
            return;
        }
        for (Segment segment : found.segments()) {
            api.delete().uri("/v3/recordings/segments/delete?path={path}&start={start}", path, segment.start())
                    .retrieve().toBodilessEntity();
        }
    }

    private MediaPathStatus status(String path) {
        try {
            return api.get().uri("/v3/paths/get/" + path).retrieve().body(MediaPathStatus.class);
        } catch (HttpClientErrorException.NotFound e) {
            return null;
        }
    }
}
