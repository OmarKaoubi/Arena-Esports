package com.esport.recruitment_service.messaging;

import com.esport.recruitment_service.config.RabbitConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;

/** Démonstration : trace dans la console chaque événement publié par Recruitment. */
@Component
public class AuditListener {

    private final EventLog eventLog;

    public AuditListener(EventLog eventLog) {
        this.eventLog = eventLog;
    }

    private static final Logger log = LoggerFactory.getLogger(AuditListener.class);

    @RabbitListener(queues = RabbitConfig.AUDIT_QUEUE, messageConverter = "rawMessageConverter")
    public void onEvent(Message message) {
        String key = message.getMessageProperties().getReceivedRoutingKey();
        String body = new String(message.getBody(), StandardCharsets.UTF_8);
        log.info("[async] {} -> {}", key, body);
        eventLog.add("RECU (via RabbitMQ)", key, body);
    }
}
