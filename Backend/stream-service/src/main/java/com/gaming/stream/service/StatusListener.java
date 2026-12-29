package com.gaming.stream.service;

import com.gaming.stream.dto.MediaChanged;
import com.gaming.stream.dto.StatusChanged;
import com.gaming.stream.enums.StreamStatus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/** Runs only after the database commit succeeded. */
@Slf4j
@Component
@RequiredArgsConstructor
public class StatusListener {

    private final SimpMessagingTemplate messaging;
    private final ViewerService viewers;

    /** The stream is still live, but its video dropped out or came back. */
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onMediaChanged(MediaChanged change) {
        try {
            messaging.convertAndSend("/topic/streams/" + change.streamId() + "/status", change);
        } catch (RuntimeException e) {
            log.warn("Could not notify media change of {}: {}", change.streamId(), e.getMessage());
        }
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onStatusChanged(StatusChanged change) {
        try {
            if (change.status() == StreamStatus.ENDED) {
                viewers.clear(change.streamId());
            }
            messaging.convertAndSend("/topic/streams/" + change.streamId() + "/status", change);
        } catch (RuntimeException e) {
            log.warn("Could not notify status change of {}: {}", change.streamId(), e.getMessage());
        }
    }
}
