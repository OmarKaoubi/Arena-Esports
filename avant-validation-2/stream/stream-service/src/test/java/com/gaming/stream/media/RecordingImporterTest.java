package com.gaming.stream.media;

import com.gaming.stream.config.MediaProperties;
import com.gaming.stream.entity.Replay;
import com.gaming.stream.entity.StreamSession;
import com.gaming.stream.enums.Platform;
import com.gaming.stream.enums.RecordingState;
import com.gaming.stream.media.MediaMtxClient.Timespan;
import com.gaming.stream.repository.ReplayRepository;
import com.gaming.stream.repository.StreamRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.client.ResourceAccessException;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class RecordingImporterTest {

    @TempDir Path directory;
    @Mock MediaMtxClient media;
    @Mock StreamRepository streams;
    @Mock ReplayRepository replays;
    @Mock PlatformTransactionManager transactions;
    @Captor ArgumentCaptor<List<Replay>> saved;

    private final StreamSession stream = MediaTestData.live(MediaTestData.nativeStream(UUID.randomUUID()));
    private final String path = "record/" + stream.getId();
    private RecordingImporter importer;

    @BeforeEach
    void setUp() {
        stream.setRecordingEnabled(true);
        stream.setRecordingState(RecordingState.PENDING);
        stream.setEndedAt(Instant.now().minusSeconds(20));
        when(streams.findByRecordingStateAndEndedAtBefore(any(), any())).thenReturn(List.of(stream));
        when(streams.findLocked(stream.getId())).thenReturn(Optional.of(stream));
        doAnswer(i -> Files.writeString(i.getArgument(2), "video")).when(media).download(anyString(), any(), any());
        MediaProperties p = MediaTestData.PROPERTIES;
        ReplayStorage storage = new ReplayStorage(new MediaProperties(p.rtmpUrl(), p.webrtcUrl(), p.hlsUrl(),
                p.apiUrl(), p.playbackUrl(), p.internalSecret(), p.reconnectGrace(), directory.toString()));
        importer = new RecordingImporter(media, storage, streams, replays, new TransactionTemplate(transactions));
    }

    @Test
    void eachStretchOfVideoBecomesAReplayThenTheOriginalIsRemoved() {
        when(media.recordings(path)).thenReturn(List.of(new Timespan("2026-01-01T10:00:00Z", 61.6),
                new Timespan("2026-01-01T10:02:00Z", 0.4), new Timespan("2026-01-01T10:03:00Z", 30)));
        importer.importPending();

        verify(replays).saveAll(saved.capture());
        assertThat(saved.getValue()).extracting(Replay::getTitle).containsExactly("Ranked (part 1)", "Ranked (part 2)");
        assertThat(saved.getValue()).extracting(Replay::getDurationSeconds).containsExactly(62, 30);
        assertThat(saved.getValue()).allSatisfy(r -> {
            assertThat(r.getPlatform()).isEqualTo(Platform.NATIVE);
            assertThat(r.getStream()).isSameAs(stream);
            assertThat(directory.resolve(r.getReplayUrl())).exists();
        });
        assertThat(stream.getRecordingState()).isEqualTo(RecordingState.READY);
        verify(media).deleteRecordings(path);
    }

    @Test
    void aFailedDownloadLeavesNothingBehindAndIsRetriedLater() {
        when(media.recordings(path)).thenReturn(List.of(new Timespan("2026-01-01T10:00:00Z", 60)));
        doAnswer(i -> {
            Files.writeString(i.getArgument(2), "half");
            throw new ResourceAccessException("cut");
        }).when(media).download(anyString(), any(), any());
        importer.importPending();

        assertThat(directory).isEmptyDirectory();
        assertThat(stream.getRecordingState()).isEqualTo(RecordingState.PENDING);
        verify(replays, never()).saveAll(any());
        verify(media, never()).deleteRecordings(anyString());
    }

    @Test
    void waitsWhileTheVideoIsStillBeingWritten() {
        when(media.isPublishing(path)).thenReturn(true);
        importer.importPending();
        verify(media, never()).recordings(anyString());
    }

    @Test
    void givesUpOnAnEmptyRecordingAfterAWhile() {
        when(media.recordings(path)).thenReturn(List.of());
        importer.importPending();
        assertThat(stream.getRecordingState()).isEqualTo(RecordingState.PENDING);
        stream.setEndedAt(Instant.now().minusSeconds(700));
        importer.importPending();
        assertThat(stream.getRecordingState()).isEqualTo(RecordingState.NONE);
    }
}
