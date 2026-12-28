package com.gaming.stream.service;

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
