package com.example.demo.dto.omok;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.Getter;
import lombok.Setter;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;

import java.io.IOException;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

@Getter
@Setter
public class GameRoom {
    private String roomId;
    private int betAmount;
    private Set<WebSocketSession> sessions = Collections.synchronizedSet(new HashSet<>());
    private static final int BOARD_SIZE = 15;
    private int[][] board;
    private WebSocketSession player1;
    private WebSocketSession player2;
    private String player1Id;
    private String player2Id;
    private int movesMade;
    private WebSocketSession currentPlayer;
    private WebSocketSession winner;
    private boolean isOver;

    public GameRoom(int betAmount, WebSocketSession creatorSession) {
        this.roomId = UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        this.betAmount = betAmount;
        this.board = new int[BOARD_SIZE][BOARD_SIZE];
        this.isOver = false;
        this.movesMade = 0;
        this.player1 = creatorSession;
        this.player1Id = (String) creatorSession.getAttributes().get("userId");
        this.sessions.add(creatorSession);
        this.currentPlayer = creatorSession;
    }

    public void addPlayer(WebSocketSession session) {
        if (this.player2 == null) {
            this.player2 = session;
            this.player2Id = (String) session.getAttributes().get("userId");
            this.sessions.add(session);
        }
    }
    
    public void removePlayer(WebSocketSession session) {
        sessions.remove(session);
    }

    public boolean isFull() {
        return this.player1 != null && this.player2 != null;
    }

    public void broadcast(Object message, ObjectMapper objectMapper) {
        sessions.forEach(session -> {
            try {
                if (session.isOpen()) {
                    String jsonMessage = objectMapper.writeValueAsString(message);
                    session.sendMessage(new TextMessage(jsonMessage));
                }
            } catch (IOException e) {
                // Handle error
            }
        });
    }

    public WebSocketSession getOpponent(WebSocketSession player) {
        if (player.getId().equals(player1.getId())) {
            return player2;
        } else if (player2 != null && player.getId().equals(player2.getId())) {
            return player1;
        }
        return null;
    }

    public void switchTurn() {
        if (player2 == null) {
            // Don't switch turns if there is no second player
            return;
        }
        // Switch between player1 and player2
        this.currentPlayer = currentPlayer.getId().equals(player1.getId()) ? player2 : player1;
    }

    public boolean placeStone(int x, int y, WebSocketSession player) {
        if (isOver || !player.getId().equals(currentPlayer.getId()) || board[y][x] != 0) {
            return false;
        }
        int playerNumber = player.getId().equals(player1.getId()) ? 1 : 2;
        board[y][x] = playerNumber;
        this.movesMade++;
        return true;
    }

    public boolean checkWin(int x, int y) {
        int playerNumber = board[y][x];
        if (playerNumber == 0) return false;

        // Directions: horizontal, vertical, diagonal (down-right), diagonal (up-right)
        int[][] dirs = {{1, 0}, {0, 1}, {1, 1}, {1, -1}};
        for (int[] d : dirs) {
            int count = 1;
            // Check in the positive direction
            for (int i = 1; i < 5; i++) {
                int nx = x + d[0] * i;
                int ny = y + d[1] * i;
                if (nx >= 0 && nx < BOARD_SIZE && ny >= 0 && ny < BOARD_SIZE && board[ny][nx] == playerNumber) {
                    count++;
                } else {
                    break;
                }
            }
            // Check in the negative direction
            for (int i = 1; i < 5; i++) {
                int nx = x - d[0] * i;
                int ny = y - d[1] * i;
                if (nx >= 0 && nx < BOARD_SIZE && ny >= 0 && ny < BOARD_SIZE && board[ny][nx] == playerNumber) {
                    count++;
                } else {
                    break;
                }
            }
            if (count >= 5) return true;
        }
        return false;
    }
}
