package com.example.demo.config;

import com.example.demo.handler.GameWebSocketHandler;
import com.example.demo.interceptor.GameChannelInterceptor;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;

@Configuration
@EnableWebSocket
public class WebSocketConfig implements WebSocketConfigurer {

    private final GameWebSocketHandler gameWebSocketHandler;
    private final GameChannelInterceptor gameChannelInterceptor;

    public WebSocketConfig(GameWebSocketHandler gameWebSocketHandler, GameChannelInterceptor gameChannelInterceptor) {
        this.gameWebSocketHandler = gameWebSocketHandler;
        this.gameChannelInterceptor = gameChannelInterceptor;
    }

    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        registry.addHandler(gameWebSocketHandler, "/ws/game/**")
                .addInterceptors(gameChannelInterceptor)
                .setAllowedOrigins("*");
    }
}
