package com.example.mediconnect_video_call.config;

import com.example.mediconnect_video_call.handler.SignalingHandler;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;

/**
 * Configures WebSocket endpoint for video call signaling.
 * Clients connect to ws://<host>/ws/video to establish signaling channel.
 */
@Configuration
@EnableWebSocket
public class WebSocketConfig implements WebSocketConfigurer {

    private static final String WEBSOCKET_ENDPOINT = "/ws/video";

    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        registry.addHandler(signalingHandler(), WEBSOCKET_ENDPOINT)
                .setAllowedOrigins("*"); // Allow connections from any origin (adjust for production)
    }

    @Bean
    public SignalingHandler signalingHandler() {
        return new SignalingHandler();
    }
}
