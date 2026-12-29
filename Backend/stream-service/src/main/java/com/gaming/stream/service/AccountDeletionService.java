package com.gaming.stream.service;

import com.gaming.stream.enums.StreamStatus;
import com.gaming.stream.repository.ChatMessageRepository;
import com.gaming.stream.repository.StreamCredentialRepository;
import com.gaming.stream.repository.StreamRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

/**
 * An administrator deleted an account on the tournament platform: nothing here may show its name or let it broadcast.
 * The streams themselves stay, like the matches over there. Doing this twice changes nothing more.
 */
@Service
@Transactional
@RequiredArgsConstructor
public class AccountDeletionService {

    /** Same words as on the tournament platform. */
    public static final String DELETED_NAME = "Joueur supprimé";

    private final StreamRepository streams;
    private final ChatMessageRepository messages;
    private final StreamCredentialRepository credentials;
    private final StreamService service;

    public void accountDeleted(UUID accountId) {
        streams.findByStreamerIdAndStatus(accountId, StreamStatus.LIVE).forEach(s -> service.end(s, Instant.now()));
        credentials.deleteByOwnerId(accountId);
        streams.renameStreamer(accountId, DELETED_NAME);
        messages.renameSender(accountId, DELETED_NAME);
    }
}
