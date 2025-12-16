package com.example.demo.handler;

import com.example.demo.dto.omok.GameMessage;
import org.springframework.web.socket.WebSocketSession;

public interface GameHandler {
    void afterConnectionEstablished(WebSocketSession session) throws Exception;
    void handleMessage(WebSocketSession session, GameMessage message) throws Exception;
    void afterConnectionClosed(WebSocketSession session) throws Exception;
}
