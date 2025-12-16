package com.example.demo.handler;

import com.example.demo.config.GameConstants;
import com.example.demo.dao.GameMapper;
import com.example.demo.dto.RankInfo;
import com.example.demo.dto.User;
import com.example.demo.dto.omok.GameMessage;
import com.example.demo.dto.omok.GameRoom;
import com.example.demo.dto.omok.OmokMatchPayloads.*;
import com.example.demo.dto.omok.OmokPayloads.*;
import com.example.demo.service.PointService;
import com.example.demo.service.UserService;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;


@Component("omokGameHandler")
@Slf4j
public class OmokGameHandler implements GameHandler {

    private static final List<Integer> ALLOWED_BETS = Arrays.asList(100, 500, 1000, 5000, 10000, 50000, 100000, 500000);

    private final ObjectMapper objectMapper;
    private final UserService userService;
    private final PointService pointService;
    private final GameMapper gameMapper;

    public OmokGameHandler(ObjectMapper objectMapper, UserService userService, PointService pointService, GameMapper gameMapper) {
        this.objectMapper = objectMapper;
        this.userService = userService;
        this.pointService = pointService;
        this.gameMapper = gameMapper;
    }

    private final Map<String, GameRoom> gameRooms = new ConcurrentHashMap<>();
    private final Map<String, String> sessionToRoomIdMap = new ConcurrentHashMap<>();

    @Getter
    @AllArgsConstructor
    private static class MatchmakingRequest {
        private final WebSocketSession session;
        private final String userId;
        private final int bet;
        private final int elo;
        private final long timestamp;
    }

    private final Map<String, MatchmakingRequest> matchmakingQueue = new ConcurrentHashMap<>();

    @Override
    public void afterConnectionEstablished(WebSocketSession session) throws Exception {
        log.info("[OMOK] WebSocket connection established: {}", session.getId());
    }

    @Override
    public void handleMessage(WebSocketSession session, GameMessage message) throws Exception {
        log.info("[OMOK] Received message from session {}: Action={}, Payload={}", session.getId(), message.getAction(), message.getPayload());

        try {
            switch (message.getAction()) {
                case "create_room":
                    handleCreateRoom(session, message.getPayload());
                    break;
                case "join_room":
                    handleJoinRoom(session, message.getPayload());
                    break;
                case "place_stone":
                    handlePlaceStone(session, message.getPayload());
                    break;
                case "join_matchmaking":
                    handleJoinMatchmaking(session, message.getPayload());
                    break;
                case "cancel_matchmaking":
                    handleCancelMatchmaking(session, message.getPayload());
                    break;
                case "chat": // 채팅 메시지 처리 추가
                    handleChatMessage(session, message.getPayload());
                    break;
                default:
                    log.warn("[OMOK] Unknown action: {}", message.getAction());
                    sendMessage(session, "error", Map.of("message", "Unknown action"));
            }
        } catch (Exception e) {
            log.error("[OMOK] Error processing message for session {}: {}", session.getId(), e.getMessage(), e);
            sendMessage(session, "error", Map.of("message", "서버 처리 중 오류가 발생했습니다. 잠시 후 다시 시도해주세요."));
        }
    }
    
    @Override
    public void afterConnectionClosed(WebSocketSession session) throws Exception {
        log.info("[OMOK] WebSocket connection closed: {}", session.getId());
        
        String userId = (String) session.getAttributes().get("userId");
        if (userId != null) {
            matchmakingQueue.remove(userId);
            log.info("[OMOK] Removed user {} from matchmaking queue due to disconnect.", userId);
        }

        String roomId = sessionToRoomIdMap.remove(session.getId());
        if (roomId != null) {
            GameRoom room = gameRooms.get(roomId);
            if (room != null && !room.isOver()) {
                room.removePlayer(session);
                
                if (!room.isFull()) {
                    room.getSessions().forEach(s -> {
                        try {
                            sendMessage(s, "error", Map.of("message", "상대방이 나갔습니다. 방이 종료됩니다."));
                        } catch (IOException e) {
                            log.error("Error sending room closure message: {}", e.getMessage());
                        }
                    });
                    gameRooms.remove(roomId);
                    log.info("[OMOK] Room {} closed because a player left before start.", roomId);
                    return;
                }

                if (room.getMovesMade() == 0) {
                    room.setOver(true);
                    log.info("[OMOK] Game in room {} aborted due to disconnect (no moves made). No point changes.", roomId);
                    
                    room.getSessions().forEach(s -> {
                        try {
                            sendMessage(s, "game_aborted", Map.of("message", "상대방의 연결이 끊겨 게임이 무효 처리되었습니다. (포인트 변동 없음)"));
                        } catch (IOException e) {
                            log.error("Error sending game aborted message: {}", e.getMessage());
                        }
                    });
                    gameRooms.remove(roomId);

                } else {
                    WebSocketSession remainingPlayer = room.getSessions().stream().findFirst().orElse(null);
                    if (remainingPlayer != null) {
                        handleGameOver(room, remainingPlayer);
                    } else {
                        gameRooms.remove(roomId);
                    }
                }
            }
        }
    }


    // Private methods for game logic, copied from OmokWebSocketHandler
    private void handleCreateRoom(WebSocketSession session, Object payload) throws IOException {
        CreateRoomPayload createRoomPayload = objectMapper.convertValue(payload, CreateRoomPayload.class);
        String userId = createRoomPayload.getUserId();
        int bet = createRoomPayload.getBet();

        if (!ALLOWED_BETS.contains(bet)) {
            sendMessage(session, "error", Map.of("message", "유효하지 않은 베팅 금액입니다."));
            return;
        }

        if (bet <= 0) {
            sendMessage(session, "error", Map.of("message", "베팅 금액은 0보다 커야 합니다."));
            return;
        }

        User user = userService.findByLoginId(userId);
        if (user == null || user.getCurrent_points() < bet) {
            sendMessage(session, "error", Map.of("message", "포인트가 부족하여 방을 생성할 수 없습니다."));
            return;
        }

        session.getAttributes().put("userId", userId);

        GameRoom room = new GameRoom(bet, session);
        gameRooms.put(room.getRoomId(), room);
        sessionToRoomIdMap.put(session.getId(), room.getRoomId());

        sendMessage(session, "room_created", Map.of("roomId", room.getRoomId()));
        log.info("[OMOK] Room created: {} by user: {}", room.getRoomId(), userId);
    }

    private void handleJoinRoom(WebSocketSession session, Object payload) throws IOException {
        JoinRoomPayload joinRoomPayload = objectMapper.convertValue(payload, JoinRoomPayload.class);
        String roomId = joinRoomPayload.getRoomId();
        String userId = joinRoomPayload.getUserId();

        GameRoom room = gameRooms.get(roomId);
        if (room == null || room.isFull()) {
            sendMessage(session, "error", Map.of("message", "참여할 수 없는 방입니다."));
            return;
        }
        
        String creatorId = (String) room.getPlayer1().getAttributes().get("userId");
        if (creatorId.equals(userId)) {
            sendMessage(session, "error", Map.of("message", "자신이 만든 방에는 참여할 수 없습니다."));
            return;
        }

        User user = userService.findByLoginId(userId);
        if (user == null || user.getCurrent_points() < room.getBetAmount()) {
            sendMessage(session, "error", Map.of("message", "포인트가 부족하여 참여할 수 없습니다."));
            return;
        }

        session.getAttributes().put("userId", userId);
        room.addPlayer(session);
        sessionToRoomIdMap.put(session.getId(), roomId);

        if (room.isFull()) {
            startGame(room);
        }
    }

    private void handlePlaceStone(WebSocketSession session, Object payload) throws IOException {
        PlaceStonePayload placeStonePayload = objectMapper.convertValue(payload, PlaceStonePayload.class);
        String roomId = sessionToRoomIdMap.get(session.getId());
        GameRoom room = gameRooms.get(roomId);

        if (room == null || room.isOver()) {
            sendMessage(session, "error", Map.of("message", "게임이 종료되었거나 유효하지 않은 방입니다."));
            return;
        }
        
        WebSocketSession currentPlayerSession = room.getCurrentPlayer();
        if (currentPlayerSession == null || !currentPlayerSession.getId().equals(session.getId())) {
            sendMessage(session, "error", Map.of("message", "현재 당신의 차례가 아니거나 게임이 유효하지 않습니다."));
            return;
        }

        boolean placed = room.placeStone(placeStonePayload.getX(), placeStonePayload.getY(), session);
        if (!placed) {
            sendMessage(session, "error", Map.of("message", "해당 위치에 돌을 놓을 수 없습니다. (이미 돌이 있거나 잘못된 위치)"));
            return;
        }

        if (room.checkWin(placeStonePayload.getX(), placeStonePayload.getY())) {
            room.setWinner(session);
            handleGameOver(room, session);
        } else {
            room.switchTurn();
            broadcastGameState(room, "update_state");
        }
    }

    private void handleJoinMatchmaking(WebSocketSession session, Object payload) throws IOException {
        JoinMatchmakingPayload joinPayload = objectMapper.convertValue(payload, JoinMatchmakingPayload.class);
        String userId = joinPayload.getUserId();
        int bet = joinPayload.getBet();

        if (!ALLOWED_BETS.contains(bet)) {
            sendMessage(session, "error", Map.of("message", "유효하지 않은 베팅 금액입니다."));
            return;
        }

        if (sessionToRoomIdMap.containsKey(session.getId()) || matchmakingQueue.containsKey(userId)) {
            sendMessage(session, "error", Map.of("message", "이미 게임에 참여 중이거나 매칭 대기열에 있습니다."));
            return;
        }

        User user = userService.findByLoginId(userId);
        if (user == null || user.getCurrent_points() < joinPayload.getBet()) {
            sendMessage(session, "error", Map.of("message", "포인트가 부족하여 매칭에 참여할 수 없습니다."));
            return;
        }

        Integer elo = gameMapper.findEloByUserIdAndGameName(user.getUser_id(), "omok");
        if (elo == null) {
            elo = 1000; 
        }

        MatchmakingRequest request = new MatchmakingRequest(session, userId, joinPayload.getBet(), elo, System.currentTimeMillis());
        matchmakingQueue.put(userId, request);
        session.getAttributes().put("userId", userId);

        sendMessage(session, "searching", Map.of("message", "상대방을 찾는 중..."));
        log.info("[OMOK] User {} joined matchmaking queue with ELO {} and bet {}", userId, elo, joinPayload.getBet());

        findAndStartMatch();
    }
    
    private void handleCancelMatchmaking(WebSocketSession session, Object payload) throws IOException {
        CancelMatchmakingPayload cancelPayload = objectMapper.convertValue(payload, CancelMatchmakingPayload.class);
        String userId = cancelPayload.getUserId();

        MatchmakingRequest request = matchmakingQueue.remove(userId);
        if (request != null) {
            log.info("[OMOK] User {} cancelled matchmaking.", userId);
            sendMessage(session, "match_cancelled", Map.of("message", "매칭이 취소되었습니다."));
        } else {
            log.warn("[OMOK] User {} tried to cancel matchmaking but was not in queue.", userId);
        }
    }

    private synchronized void findAndStartMatch() throws IOException {
        if (matchmakingQueue.size() < 2) {
            return;
        }

        List<MatchmakingRequest> players = new ArrayList<>(matchmakingQueue.values());
        for (int i = 0; i < players.size(); i++) {
            for (int j = i + 1; j < players.size(); j++) {
                MatchmakingRequest p1 = players.get(i);
                MatchmakingRequest p2 = players.get(j);

                // Match only if bets are identical
                if (p1.getBet() != p2.getBet()) {
                    continue;
                }

                // At this point, bets are identical, so finalBet is p1.getBet() (or p2.getBet())
                int finalBet = p1.getBet();
                
                matchmakingQueue.remove(p1.getUserId());
                matchmakingQueue.remove(p2.getUserId());
                log.info("[OMOK] Found potential match: {} and {}", p1.getUserId(), p2.getUserId());

                GameRoom room = new GameRoom(finalBet, p1.getSession());
                room.addPlayer(p2.getSession());
                gameRooms.put(room.getRoomId(), room);
                sessionToRoomIdMap.put(p1.getSession().getId(), room.getRoomId());
                sessionToRoomIdMap.put(p2.getSession().getId(), room.getRoomId());
                startGame(room);
                return; 
            }
        }
    }
    
    private void handleChatMessage(WebSocketSession session, Object payload) throws IOException {
        @SuppressWarnings("unchecked")
        Map<String, String> data = objectMapper.convertValue(payload, Map.class);
        String roomId = data.get("roomId");
        String message = data.get("message");
        String senderId = (String) session.getAttributes().get("userId");

        GameRoom room = gameRooms.get(roomId);
        if (room == null) {
            sendMessage(session, "error", Map.of("message", "채팅을 보낼 수 없는 방입니다."));
            return;
        }

        User sender = userService.findByLoginId(senderId);
        if (sender == null) {
            sendMessage(session, "error", Map.of("message", "사용자 정보를 찾을 수 없습니다."));
            return;
        }

        Map<String, String> messagePayload = new HashMap<>();
        messagePayload.put("sender", sender.getNickname());
        messagePayload.put("message", message);

        room.getSessions().forEach(s -> {
            try {
                sendMessage(s, "new_message", messagePayload);
            } catch (IOException e) {
                log.error("[OMOK] Error sending chat message to session {}", s.getId(), e);
            }
        });
    }

    private void startGame(GameRoom room) throws IOException {
        WebSocketSession player1Session = room.getPlayer1();
        WebSocketSession player2Session = room.getPlayer2();

        if (player1Session == null || player2Session == null) {
            log.error("[OMOK] startGame: One or both player sessions are null. Aborting game {}.", room.getRoomId());
            gameRooms.remove(room.getRoomId());
            return;
        }

        String user1Id = (String) player1Session.getAttributes().get("userId");
        String user2Id = (String) player2Session.getAttributes().get("userId");

        if (user1Id == null || user2Id == null) {
            log.error("[OMOK] startGame: Could not get user ID from one or both player sessions for game {}. Aborting.", room.getRoomId());
            room.getSessions().forEach(s -> {
                try {
                    sendMessage(s, "error", Map.of("message", "플레이어 정보를 가져오는 데 실패하여 게임을 시작할 수 없습니다."));
                } catch (IOException e) {
                    log.error("[OMOK] Error sending error message: {}", e.getMessage());
                }
            });
            gameRooms.remove(room.getRoomId());
            return;
        }
        
        User user1 = userService.findByLoginId(user1Id);
        User user2 = userService.findByLoginId(user2Id);

        if (user1 == null || user2 == null) {
            log.error("[OMOK] startGame: Could not find user data for {} or {}. Aborting game {}.", user1Id, user2Id, room.getRoomId());
            room.getSessions().forEach(s -> {
                try {
                    sendMessage(s, "error", Map.of("message", "사용자 정보를 찾을 수 없어 게임이 시작되지 못했습니다."));
                } catch (IOException e) {
                    log.error("[OMOK] Error sending error message: {}", e.getMessage());
                }
            });
            gameRooms.remove(room.getRoomId());
            return;
        }
        
        RankInfo user1RankInfo = userService.getUserRankDetails(user1.getCurrent_points());
        RankInfo user2RankInfo = userService.getUserRankDetails(user2.getCurrent_points());

        log.info("[OMOK] Game started in room: {}. Players: {}, {}", room.getRoomId(), user1Id, user2Id);
        
        broadcastSystemMessage(room, "게임이 시작되었습니다.", "system");

        Map<String, Object> gameStartPayload = new HashMap<>();
        gameStartPayload.put("roomId", room.getRoomId());
        gameStartPayload.put("board", room.getBoard());
        
        WebSocketSession initialCurrentPlayer = room.getCurrentPlayer();
        String currentPlayerId = null;
        if (initialCurrentPlayer != null && initialCurrentPlayer.getAttributes() != null) {
            Object userIdObj = initialCurrentPlayer.getAttributes().get("userId");
            if(userIdObj != null) {
                currentPlayerId = (String) userIdObj;
            }
        }
        gameStartPayload.put("currentPlayerId", currentPlayerId);

        gameStartPayload.put("isOver", room.isOver());
        gameStartPayload.put("playerNicknames", Arrays.asList(user1.getNickname(), user2.getNickname()));
        gameStartPayload.put("playerEmails", Arrays.asList(user1Id, user2Id));
        gameStartPayload.put("betAmount", room.getBetAmount());
        gameStartPayload.put("playerRanks", Arrays.asList(user1RankInfo, user2RankInfo));

        room.getSessions().forEach(s -> {
            try {
                sendMessage(s, "game_start", gameStartPayload);
            } catch (IOException e) {
                log.error("[OMOK] Error broadcasting game start: {}", e.getMessage());
            }
        });
    }

    private void handleGameOver(GameRoom room, WebSocketSession winnerSession) throws IOException {
        if (room.isOver()) return;

        room.setOver(true);
        
        if (winnerSession == null) {
            log.warn("[OMOK] handleGameOver called with a null winnerSession for room {}. Closing room without resolution.", room.getRoomId());
            gameRooms.remove(room.getRoomId());
            room.getSessions().forEach(s -> sessionToRoomIdMap.remove(s.getId()));
            return;
        }

        room.setWinner(winnerSession);

        WebSocketSession loserSession = room.getOpponent(winnerSession);
        String winnerId = (winnerSession.getAttributes() != null) ? (String) winnerSession.getAttributes().get("userId") : null;

        if (winnerId == null) {
            log.error("[OMOK] handleGameOver: Could not determine winner's user ID for game {}. Aborting point transfer.", room.getRoomId());
            gameRooms.remove(room.getRoomId());
            room.getSessions().forEach(s -> sessionToRoomIdMap.remove(s.getId()));
            return;
        }

        User winner = userService.findByLoginId(winnerId);
        if (winner == null) {
            log.error("[OMOK] handleGameOver: Could not find winner user data for {}. Aborting point transfer for game {}.", winnerId, room.getRoomId());
            gameRooms.remove(room.getRoomId());
            room.getSessions().forEach(s -> sessionToRoomIdMap.remove(s.getId()));
            return;
        }
        
    	gameMapper.upsertGameRank(winner.getUser_id(), GameConstants.GAME_OMOK, GameConstants.RESULT_WIN);
        gameMapper.updateEloScore(winner.getUser_id(), GameConstants.GAME_OMOK, 100);
        pointService.updateuserPoint(winner.getUser_id(), room.getBetAmount());
        pointService.updatePoint(winner.getUser_id(), room.getBetAmount(), winner.getCurrent_points() + room.getBetAmount(), "omok", "WIN", room.getRoomId());

        String loserId = null;
        if (loserSession != null && loserSession.getAttributes() != null) {
            loserId = (String) loserSession.getAttributes().get("userId");
        } else {
            String player1Id = room.getPlayer1Id();
            String player2Id = room.getPlayer2Id();
            if (player1Id != null && player2Id != null) {
                loserId = winnerId.equals(player1Id) ? player2Id : player1Id;
            }
        }

        if (loserId != null) {
            User loser = userService.findByLoginId(loserId);
            if (loser != null) {
                gameMapper.upsertGameRank(loser.getUser_id(), GameConstants.GAME_OMOK, GameConstants.RESULT_LOSE);
                gameMapper.updateEloScore(loser.getUser_id(), GameConstants.GAME_OMOK, -50);
                pointService.updateuserPoint(loser.getUser_id(), -room.getBetAmount());
                pointService.updatePoint(loser.getUser_id(), room.getBetAmount(), loser.getCurrent_points() - room.getBetAmount(), "omok", "SPEND", room.getRoomId());
            } else {
                log.warn("[OMOK] handleGameOver: Could not find loser user data for {}. Skipping point logging for loser in game {}.", loserId, room.getRoomId());
            }
        } else {
            log.warn("[OMOK] handleGameOver: Could not determine loser's ID for game {}. Skipping point deduction.", room.getRoomId());
        }
        
        log.info("[OMOK] Game over in room: {}. Winner: {}", room.getRoomId(), winnerId);
        
        String messageText = "system";
        String className = "게임이 무승부로 종료되었습니다.";
        if (winner != null) {
            messageText = winner.getNickname() + "님이 승리했습니다!";
            className = "win";
             if (loserSession == null) {
                 messageText = winner.getNickname() + "님이 상대방의 연결 끊김으로 승리했습니다!";
             }
        }
        broadcastSystemMessage(room, messageText, className);

        broadcastGameState(room, "game_over");

        gameRooms.remove(room.getRoomId());
        room.getSessions().forEach(s -> sessionToRoomIdMap.remove(s.getId()));
    }

    private void sendMessage(WebSocketSession session, String action, Object payload) throws IOException {
        if (!session.isOpen()) return;
        Map<String, Object> message = new HashMap<>();
        message.put("action", action);
        message.put("payload", payload);
        session.sendMessage(new TextMessage(objectMapper.writeValueAsString(message)));
    }
    
    private void broadcastGameState(GameRoom room, String action) {
        Map<String, Object> gameState = new HashMap<>();
        gameState.put("roomId", room.getRoomId());
        gameState.put("board", room.getBoard());
        gameState.put("isOver", room.isOver());

        if (room.isOver()) {
            WebSocketSession winnerSession = room.getWinner();
            if (winnerSession != null && winnerSession.getAttributes() != null) {
                String winnerId = (String) winnerSession.getAttributes().get("userId");
                if (winnerId != null) {
                    User winnerUser = userService.findByLoginId(winnerId);
                    if (winnerUser != null) {
                        gameState.put("winnerId", winnerId);
                        gameState.put("winnerNickname", winnerUser.getNickname());
                    }
                }
            }
            gameState.put("currentPlayerId", null);
        } else {
            WebSocketSession currentPlayerSession = room.getCurrentPlayer();
            if (currentPlayerSession != null && currentPlayerSession.getAttributes() != null) {
                String currentPlayerId = (String) currentPlayerSession.getAttributes().get("userId");
                gameState.put("currentPlayerId", currentPlayerId);
            } else {
                gameState.put("currentPlayerId", null);
            }
        }

        room.getSessions().forEach(s -> {
            try {
                sendMessage(s, action, gameState);
            } catch (IOException e) {
                log.error("[OMOK] Error broadcasting game state: {}", e.getMessage());
            }
        });
    }

    private void broadcastSystemMessage(GameRoom room, String message, String className) {
        Map<String, String> messagePayload = new HashMap<>();
        messagePayload.put("sender", "시스템");
        messagePayload.put("message", message);
        messagePayload.put("className", className); // 클라이언트에서 CSS 클래스 적용을 위해 전달

        room.getSessions().forEach(s -> {
            try {
                sendMessage(s, "new_message", messagePayload);
            } catch (IOException e) {
                log.error("[OMOK] Error broadcasting system message to room {}", room.getRoomId(), e);
            }
        });
    }
}