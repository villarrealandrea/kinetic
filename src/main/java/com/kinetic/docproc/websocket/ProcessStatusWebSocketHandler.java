package com.kinetic.docproc.websocket;

import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

@Component
public class ProcessStatusWebSocketHandler extends TextWebSocketHandler {

    private final WebSocketProcessUpdateNotifier notifier;

    public ProcessStatusWebSocketHandler(WebSocketProcessUpdateNotifier notifier) {
        this.notifier = notifier;
    }

    @Override
    public void afterConnectionEstablished(WebSocketSession session) {
        notifier.register(session);
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        notifier.unregister(session);
    }
}
