package com.kinetic.docproc.websocket;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;

@Configuration
@EnableWebSocket
public class WebSocketConfig implements WebSocketConfigurer {

    private final ProcessStatusWebSocketHandler processStatusWebSocketHandler;

    public WebSocketConfig(ProcessStatusWebSocketHandler processStatusWebSocketHandler) {
        this.processStatusWebSocketHandler = processStatusWebSocketHandler;
    }

    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        registry.addHandler(processStatusWebSocketHandler, "/ws/process").setAllowedOrigins("*");
    }
}
