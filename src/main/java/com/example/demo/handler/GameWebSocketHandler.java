package com.example.demo.handler;

import java.io.IOException;
import java.util.Map;

import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import com.example.demo.dto.omok.GameMessage;
import com.fasterxml.jackson.databind.ObjectMapper;

import lombok.extern.slf4j.Slf4j;

@Component
@Slf4j
public class GameWebSocketHandler extends TextWebSocketHandler {

    private final Map<String, GameHandler> gameHandlers;
    private final ObjectMapper objectMapper;

    public GameWebSocketHandler(Map<String, GameHandler> gameHandlers, ObjectMapper objectMapper) {
        this.gameHandlers = gameHandlers;
        this.objectMapper = objectMapper;
    }

    @Override
    public void afterConnectionEstablished(WebSocketSession session) throws Exception {
        GameHandler handler = getGameHandler(session);
        if (handler != null) {
            handler.afterConnectionEstablished(session);
        }
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) throws Exception {
        GameHandler handler = getGameHandler(session);
        if (handler != null) {
            GameMessage gameMessage = objectMapper.readValue(message.getPayload(), GameMessage.class);
            handler.handleMessage(session, gameMessage);
        }
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) throws Exception {
        GameHandler handler = getGameHandler(session);
        if (handler != null) {
            handler.afterConnectionClosed(session);
        }
    }

    private GameHandler getGameHandler(WebSocketSession session) throws IOException {
        String gameType = (String) session.getAttributes().get("gameType");
        if (gameType == null) {
            log.error("gameType not found in session attributes. Closing session {}", session.getId());
            session.close(CloseStatus.POLICY_VIOLATION.withReason("GameType not specified."));
            return null;
        }

        // Spring Bean 이름은 일반적으로 클래스 이름의 첫 글자를 소문자로 시작합니다.
        // ex: OmokGameHandler -> omokGameHandler
        String handlerName = gameType.toLowerCase() + "GameHandler";
        GameHandler handler = gameHandlers.get(handlerName);
        
        if (handler == null) {
            log.error("No handler found for gameType: '{}' (handler name: '{}'). Closing session {}", gameType, handlerName, session.getId());
            session.close(CloseStatus.POLICY_VIOLATION.withReason("Unsupported gameType: " + gameType));
            return null;
        }
        return handler;
    }
}
