package com.kinetic.docproc.websocket;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.kinetic.docproc.service.ProcessUpdateNotifier;
import java.io.IOException;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;

@Component
public class WebSocketProcessUpdateNotifier implements ProcessUpdateNotifier {

    private static final Logger log = LoggerFactory.getLogger(WebSocketProcessUpdateNotifier.class);

    private final Set<WebSocketSession> sessions = ConcurrentHashMap.newKeySet();
    private final ObjectMapper objectMapper;

    public WebSocketProcessUpdateNotifier(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    void register(WebSocketSession session) {
        sessions.add(session);
    }

    void unregister(WebSocketSession session) {
        sessions.remove(session);
    }

    @Override
    public void notifyProcessUpdated(UUID processId) {
        if (sessions.isEmpty()) {
            return;
        }
        try {
            String payload =
                    objectMapper.writeValueAsString(
                            java.util.Map.of("type", "process_updated", "process_id", processId.toString()));
            TextMessage msg = new TextMessage(payload);
            for (WebSocketSession s : sessions) {
                if (s.isOpen()) {
                    synchronized (s) {
                        s.sendMessage(msg);
                    }
                }
            }
        } catch (IOException e) {
            log.warn("WebSocket broadcast failed: {}", e.getMessage());
        }
    }
}
