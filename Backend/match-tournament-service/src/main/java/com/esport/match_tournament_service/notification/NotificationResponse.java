package com.esport.match_tournament_service.notification;

import java.time.Instant;
import java.util.List;

public record NotificationResponse(Long id, NotificationType type, Long tournamentId, String streamId, String title, String message,
                                   Instant createdAt, boolean read) {

    public static NotificationResponse from(Notification n) {
        return new NotificationResponse(n.getId(), n.getType(), n.getTournamentId(), n.getStreamId(), n.getTitle(), n.getMessage(),
                n.getCreatedAt(), n.getReadAt() != null);
    }

    public record Page(long unread, List<NotificationResponse> items) {
    }
}
