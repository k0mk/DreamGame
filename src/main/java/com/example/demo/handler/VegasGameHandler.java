package com.example.demo.handler;

import com.example.demo.config.GameConstants;
import com.example.demo.dao.GameMapper;
import com.example.demo.dto.User;
import com.example.demo.dto.game.Dice;
import com.example.demo.dto.game.Player;
import com.example.demo.dto.game.VegasGame;
import com.example.demo.dto.omok.GameMessage;
import com.example.demo.service.PointService;
import com.example.demo.service.UserService;
import com.fasterxml.jackson.databind.ObjectMapper;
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
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

@Component("vegasGameHandler")
@Slf4j
public class VegasGameHandler implements GameHandler {

    private static final List<Integer> ALLOWED_BETS = Arrays.asList(100, 500, 1000, 5000, 10000, 50000, 100000, 500000);

    private final ObjectMapper objectMapper;
    private final UserService userService;
    private final GameMapper gameMapper;
    private final PointService pointService;

    // --- Synchronization Locks ---
    private final Object matchmakingLock = new Object();

    public VegasGameHandler(ObjectMapper objectMapper, UserService userService, GameMapper gameMapper, PointService pointService) {
        this.objectMapper = objectMapper;
        this.userService = userService;
        this.gameMapper = gameMapper;
        this.pointService = pointService;
    }

    private final Map<String, VegasGame> vegasGames = new ConcurrentHashMap<>();
    private final Map<String, String> sessionToGameIdMap = new ConcurrentHashMap<>();
    private final Map<Integer, Map<Integer, List<WebSocketSession>>> matchmakingQueue = new ConcurrentHashMap<>();

    @Override
    public void afterConnectionEstablished(WebSocketSession session) throws Exception {
        log.info("[VEGAS] WebSocket connection established: {}", session.getId());
    }

    @Override
    public void handleMessage(WebSocketSession session, GameMessage message) throws Exception {
        log.info("[VEGAS] Received message from session {}: Action={}, Payload={}", session.getId(), message.getAction(), message.getPayload());

        try {
            switch (message.getAction()) {
                case "create_vegas_room":
                    handleCreateVegasRoom(session, message.getPayload());
                    break;
                case "join_vegas_room":
                    handleJoinVegasRoom(session, message.getPayload());
                    break;
                case "start_vegas_game":
                    handleStartVegasGame(session, message.getPayload());
                    break;
                case "roll_dice":
                    handleRollDice(session, message.getPayload());
                    break;
                case "place_dice":
                    handlePlaceDice(session, message.getPayload());
                    break;
                case "chat":
                    handleChatMessage(session, message.getPayload());
                    break;
                case "join_vegas_matchmaking":
                    handleJoinVegasMatchmaking(session, message.getPayload());
                    break;
                case "cancel_vegas_matchmaking":
                    handleCancelVegasMatchmaking(session, message.getPayload());
                    break;
                default:
                    log.warn("[VEGAS] Unknown action: {}", message.getAction());
                    sendMessage(session, "error", Map.of("message", "Unknown action"));
            }
        } catch (Exception e) {
            log.error("[VEGAS] Error processing message for session {}: {}", session.getId(), e.getMessage(), e);
            sendMessage(session, "error", Map.of("message", "서버 처리 중 오류가 발생했습니다. 잠시 후 다시 시도해주세요."));
        }
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session) throws Exception {
        log.info("[VEGAS] WebSocket connection closed: {}", session.getId());
        
        // --- Atomically remove from matchmaking queue ---
        synchronized (matchmakingLock) {
            matchmakingQueue.values().forEach(betMap -> 
                betMap.values().forEach(sessionList -> 
                    sessionList.removeIf(s -> s.getId().equals(session.getId()))
                )
            );
        }

        String gameId = sessionToGameIdMap.remove(session.getId());
        if (gameId != null) {
            VegasGame game = vegasGames.get(gameId);
            if (game != null) {
                // --- Atomic update of game state on player disconnect ---
                synchronized (game) {
                    log.info("[VEGAS] Player {} left game {}.", session.getId(), gameId);
                    
                    Player leavingPlayer = game.getPlayers().stream()
                        .filter(p -> p.getSession().getId().equals(session.getId()))
                        .findFirst().orElse(null);

                    if (leavingPlayer == null) return; // Already removed or not in game

                    boolean wasCurrentPlayer = game.getCurrentPlayer() != null && game.getCurrentPlayer().equals(leavingPlayer);

                    game.getPlayers().remove(leavingPlayer);

                    if (game.getPlayers().isEmpty()) {
                        vegasGames.remove(gameId);
                        log.info("[VEGAS] Game room {} removed as all players left.", gameId);
                    } else {
                        if (wasCurrentPlayer && game.isGameStarted()) {
                            game.nextPlayerTurn(); // Safely advance turn
                        }
                        
                        broadcastVegasGameState(game, "player_left");

                        if (game.getPlayers().size() < 2 && game.isGameStarted()) {
                            // TODO: 남은 플레이어에게 승리 처리 및 포인트/ELO 정산
                            broadcastVegasGameState(game, "vegas_game_aborted");
                            // Clean up remaining players from session map
                            game.getPlayers().forEach(p -> sessionToGameIdMap.remove(p.getSession().getId()));
                            vegasGames.remove(gameId);
                            log.info("[VEGAS] Game {} aborted due to insufficient players.", gameId);
                        }
                    }
                }
            }
        }
    }
    
    private void handleJoinVegasMatchmaking(WebSocketSession session, Object payload) throws IOException {
        if (!(payload instanceof Map)) {
            sendMessage(session, "error", Map.of("message", "Invalid request format."));
            return;
        }
        @SuppressWarnings("unchecked")
        Map<String, Object> data = (Map<String, Object>) payload;
        
        String userId = (String) data.get("userId");
        int bet = (int) data.get("bet");
        int playerCount = (int) data.get("playerCount");

        // Bet validation
        if (!ALLOWED_BETS.contains(bet)) {
            sendMessage(session, "error", Map.of("message", "유효하지 않은 베팅 금액입니다."));
            return;
        }

        // Bet validation
        if (!ALLOWED_BETS.contains(bet)) {
            sendMessage(session, "error", Map.of("message", "유효하지 않은 베팅 금액입니다."));
            return;
        }

        // Bet validation
        if (!ALLOWED_BETS.contains(bet)) {
            sendMessage(session, "error", Map.of("message", "유효하지 않은 베팅 금액입니다."));
            return;
        }

        session.getAttributes().put("userId", userId);
        
        synchronized (matchmakingLock) {
            List<WebSocketSession> queue = matchmakingQueue
                .computeIfAbsent(playerCount, k -> new ConcurrentHashMap<>())
                .computeIfAbsent(bet, k -> new ArrayList<>());
            
            if (!queue.stream().anyMatch(s -> s.getId().equals(session.getId()))) {
                queue.add(session);
            }

            if (queue.size() >= playerCount) {
                List<WebSocketSession> matchedSessions = new ArrayList<>(queue.subList(0, playerCount));
                queue.subList(0, playerCount).clear();

                List<Player> players = new ArrayList<>();
                for (WebSocketSession playerSession : matchedSessions) {
                    User user = userService.findByLoginId((String) playerSession.getAttributes().get("userId"));
                    if (user != null) {
                        players.add(new Player(user.getNickname(), user.getUser_id(), playerSession));
                    }
                }

                if (players.size() != playerCount) {
                     log.error("[VEGAS] Matchmaking error: Not all users were found. Aborting match.");
                     return;
                }

                VegasGame newGame = new VegasGame(players, bet);
                vegasGames.put(newGame.getGameId(), newGame);

                for (Player player : players) {
                    sessionToGameIdMap.put(player.getSession().getId(), newGame.getGameId());
                }

                newGame.startNewRound();
                broadcastVegasGameState(newGame, "vegas_game_started");
                log.info("[VEGAS] Match found for {} players with bet {}. Game {} created.", playerCount, bet, newGame.getGameId());
                broadcastSystemMessage(newGame, "매치가 성사되었습니다! 게임을 시작합니다.", "system");
                requestDiceRoll(newGame.getCurrentPlayer());

            } else {
                sendMessage(session, "vegas_searching", Map.of("message", "상대방을 찾는 중입니다... (" + queue.size() + "/" + playerCount + ")"));
            }
        }
    }

    private void handleCancelVegasMatchmaking(WebSocketSession session, Object payload) throws IOException {
        synchronized (matchmakingLock) {
            matchmakingQueue.values().forEach(betMap -> 
                betMap.values().forEach(sessionList -> 
                    sessionList.removeIf(s -> s.getId().equals(session.getId()))
                )
            );
        }
        sendMessage(session, "vegas_match_cancelled", Map.of("message", "매칭이 취소되었습니다."));
        log.info("[VEGAS] Matchmaking cancelled by user {}", session.getAttributes().get("userId"));
    }


    private void handleCreateVegasRoom(WebSocketSession session, Object payload) throws IOException {
        if (!(payload instanceof Map)) { /* ... error handling ... */ return; }
        @SuppressWarnings("unchecked")
        Map<String, Object> data = (Map<String, Object>) payload;

        String userId = (String) data.get("userId");
        Integer bet = (Integer) data.get("bet");

        if (!ALLOWED_BETS.contains(bet)) {
            sendMessage(session, "error", Map.of("message", "유효하지 않은 베팅 금액입니다."));
            return;
        }

        if (bet == null || bet <= 0) {
            sendMessage(session, "error", Map.of("message", "유효한 베팅 금액이 필요합니다."));
            return;
        }

        User user = userService.findByLoginId(userId);
        if (user == null) {
            sendMessage(session, "error", Map.of("message", "사용자 정보를 찾을 수 없습니다."));
            return;
        }
        
        if (user.getCurrent_points() < bet) {
            sendMessage(session, "error", Map.of("message", "포인트가 부족합니다."));
            return;
        }

        if (sessionToGameIdMap.containsKey(session.getId())) {
             sendMessage(session, "error", Map.of("message", "이미 다른 게임방에 참여 중입니다."));
             return;
        }

        Player creator = new Player(user.getNickname(), user.getUser_id(), session);
        List<Player> players = new ArrayList<>();
        players.add(creator);

        VegasGame newGame = new VegasGame(players, bet);
        vegasGames.put(newGame.getGameId(), newGame);
        sessionToGameIdMap.put(session.getId(), newGame.getGameId());
        session.getAttributes().put("userId", userId);

        sendMessage(session, "vegas_room_created", Map.of("gameId", newGame.getGameId()));
        log.info("[VEGAS] Vegas room {} created by {}", newGame.getGameId(), userId);
        broadcastVegasGameState(newGame, "vegas_lobby_update");
    }

    private void handleJoinVegasRoom(WebSocketSession session, Object payload) throws IOException {
        if (!(payload instanceof Map)) { /* ... error handling ... */ return; }
        @SuppressWarnings("unchecked")
        Map<String, Object> data = (Map<String, Object>) payload;
        
        String gameId = (String) data.get("gameId");
        String userId = (String) data.get("userId");

        VegasGame game = vegasGames.get(gameId);
        if (game == null) {
            sendMessage(session, "error", Map.of("message", "존재하지 않는 게임방입니다."));
            return;
        }

        // Validate game's bet amount
        if (!ALLOWED_BETS.contains(game.getBetAmount())) {
            sendMessage(session, "error", Map.of("message", "유효하지 않은 게임 베팅 금액입니다."));
            return;
        }

        // Validate game's bet amount
        if (!ALLOWED_BETS.contains(game.getBetAmount())) {
            sendMessage(session, "error", Map.of("message", "유효하지 않은 게임 베팅 금액입니다."));
            return;
        }

        synchronized (game) {
            if (game.getPlayers().size() >= 5) {
                sendMessage(session, "error", Map.of("message", "게임방이 가득 찼습니다."));
                return;
            }

            User user = userService.findByLoginId(userId);
            if (user == null) {
                sendMessage(session, "error", Map.of("message", "사용자 정보를 찾을 수 없습니다."));
                return;
            }

            if (user.getCurrent_points() < game.getBetAmount()) {
                sendMessage(session, "error", Map.of("message", "베팅 금액이 부족합니다."));
                return;
            }
            
            if (sessionToGameIdMap.containsKey(session.getId())) {
                sendMessage(session, "error", Map.of("message", "이미 다른 게임방에 참여 중입니다."));
                return;
            }
            boolean alreadyJoined = game.getPlayers().stream().anyMatch(p -> p.getUserId().equals(user.getUser_id()));
            if(alreadyJoined) {
                sendMessage(session, "error", Map.of("message", "이미 게임에 참여 중입니다."));
                return;
            }

            Player newPlayer = new Player(user.getNickname(), user.getUser_id(), session);
            game.getPlayers().add(newPlayer);
            sessionToGameIdMap.put(session.getId(), gameId);
            session.getAttributes().put("userId", userId);

            broadcastVegasGameState(game, "vegas_lobby_update");
            log.info("[VEGAS] User {} joined Vegas room {}", userId, gameId);
        }
    }

    private void handleStartVegasGame(WebSocketSession session, Object payload) throws IOException {
        if (!(payload instanceof Map)) { /* ... */ return; }
        @SuppressWarnings("unchecked")
        Map<String, Object> data = (Map<String, Object>) payload;
        
        if (!(data.get("gameId") instanceof String) || !(data.get("userId") instanceof String)) { /* ... */ return; }
        String gameId = (String) data.get("gameId");
        String userId = (String) data.get("userId");

        VegasGame game = vegasGames.get(gameId);
        if (game == null) { /* ... error handling ... */ return; }

        synchronized (game) {
            User user = userService.findByLoginId(userId);
            if (user == null) { /* ... error handling ... */ return; }

            if (game.getPlayers().size() < 2) {
                sendMessage(session, "error", Map.of("message", "최소 2명 이상의 플레이어가 필요합니다."));
                return;
            }
            if (!Objects.equals(game.getPlayers().get(0).getUserId(), user.getUser_id())) {
                sendMessage(session, "error", Map.of("message", "방장만 게임을 시작할 수 있습니다."));
                return;
            }
            if (game.isGameStarted()) {
                sendMessage(session, "error", Map.of("message", "이미 시작된 게임입니다."));
                return;
            }

            game.startNewRound(); 
            broadcastVegasGameState(game, "vegas_game_started");
            log.info("[VEGAS] Game {} started. Round {}", gameId, game.getRound());
            broadcastSystemMessage(game, "게임이 시작되었습니다. 첫 번째 라운드!", "system");
            
            requestDiceRoll(game.getCurrentPlayer());
        }
    }
    
    private void handleRollDice(WebSocketSession session, Object payload) throws IOException {
        if (!(payload instanceof Map)) { /* ... */ return; }
        @SuppressWarnings("unchecked")
        Map<String, Object> data = (Map<String, Object>) payload;

        if (!(data.get("gameId") instanceof String) || !(data.get("userId") instanceof Number)) {
             sendMessage(session, "error", Map.of("message", "Invalid payload for roll_dice."));
             return;
        }
        String gameId = (String) data.get("gameId");
        Long userId = ((Number) data.get("userId")).longValue();
        
        VegasGame game = vegasGames.get(gameId);
        if (game == null) { /* ... */ return; }
        
        synchronized (game) {
            if (game.getCurrentPlayer() == null || !Objects.equals(game.getCurrentPlayer().getUserId(), userId)) {
                sendMessage(session, "error", Map.of("message", "당신의 턴이 아닙니다."));
                return;
            }
            if (!game.getCurrentPlayer().hasMoreDiceToRoll()) {
                sendMessage(session, "error", Map.of("message", "더 이상 굴릴 주사위가 없습니다. 주사위를 배치해야 합니다."));
                return;
            }

            List<Dice> rolledDice = game.rollCurrentPlayerDice();
            broadcastVegasGameState(game, "dice_rolled");
            log.info("[VEGAS] Player {} rolled dice in game {}: {}", userId, gameId, rolledDice.stream().map(Dice::getValue).collect(Collectors.toList()));
            
            if (rolledDice.stream().map(Dice::getValue).distinct().count() == 1 && rolledDice.size() > 1) {
                broadcastSystemMessage(game, game.getCurrentPlayer().getNickname() + "님이 같은 값의 주사위를 굴렸습니다! 강제로 배치됩니다.", "system");
            }
        }
    }

    private void handlePlaceDice(WebSocketSession session, Object payload) throws IOException {
        if (!(payload instanceof Map)) { /* ... */ return; }
        @SuppressWarnings("unchecked")
        Map<String, Object> data = (Map<String, Object>) payload;

        if (!(data.get("gameId") instanceof String) || !(data.get("userId") instanceof Number) || !(data.get("casinoNumber") instanceof Integer) || !(data.get("diceValue") instanceof Integer) ) { /* ... */ return; }
        String gameId = (String) data.get("gameId");
        Long userId = ((Number) data.get("userId")).longValue();
        int casinoNumber = (int) data.get("casinoNumber");
        int diceValue = (int) data.get("diceValue");

        VegasGame game = vegasGames.get(gameId);
        if (game == null) { /* ... */ return; }
        
        synchronized (game) {
            if (game.getCurrentPlayer() == null || !Objects.equals(game.getCurrentPlayer().getUserId(), userId)) {
                sendMessage(session, "error", Map.of("message", "당신의 턴이 아닙니다."));
                return;
            }

            boolean placed = game.placeDice(userId, casinoNumber, diceValue);
            if (!placed) {
                sendMessage(session, "error", Map.of("message", "주사위를 배치할 수 없습니다. (굴린 주사위에 해당 값이 없거나 잘못된 카지노 번호)"));
                return;
            }
            
            log.info("[VEGAS] Player {} placed dice with value {} at casino {} in game {}", userId, diceValue, casinoNumber, gameId);
            
            if (game.getCurrentPlayer().hasRolledDiceToPlace()) {
                broadcastVegasGameState(game, "dice_placed");
            } else { // Player has placed all their rolled dice for this turn
                if (game.isRoundOver()) {
                    game.endRound();
                    broadcastVegasGameState(game, "round_ended");
                    broadcastSystemMessage(game, "라운드가 종료되었습니다. 정산 시작!", "system");

                    if (game.isGameOver()) {
                        game.calculateFinalScores();

                        List<Player> finalRanking = game.getPlayers();
                        int betAmount = game.getBetAmount();
                        
                        // Handle winner
                        Player winner = finalRanking.get(0);
                        int winnerPrize = betAmount * (finalRanking.size() - 1);
                        User winnerUser = userService.getUserProfile(winner.getUserId());
                        if (winnerUser != null) {
                            pointService.updateuserPoint(winner.getUserId(), winnerPrize);
                            pointService.updatePoint(winner.getUserId(), winnerPrize, winnerUser.getCurrent_points() + winnerPrize, "Vegas Win", GameConstants.TX_WIN, GameConstants.GAME_VEGAS);
                            gameMapper.upsertGameRank(winner.getUserId(), GameConstants.GAME_VEGAS, GameConstants.RESULT_WIN);
                            gameMapper.updateEloScore(winner.getUserId(), GameConstants.GAME_VEGAS, 100);
                        }
                        
                        // Handle losers
                        for (int i = 1; i < finalRanking.size(); i++) {
                            Player loser = finalRanking.get(i);
                            User loserUser = userService.getUserProfile(loser.getUserId());
                            if (loserUser != null) {
                                pointService.updateuserPoint(loser.getUserId(), -betAmount);
                                pointService.updatePoint(loser.getUserId(), betAmount, loserUser.getCurrent_points() - betAmount, "Vegas Loss", GameConstants.TX_SPEND, GameConstants.GAME_VEGAS);
                                
                                int eloChange = (i == 1) ? -50 : -100;
                                gameMapper.upsertGameRank(loser.getUserId(), GameConstants.GAME_VEGAS, GameConstants.RESULT_LOSE);
                                gameMapper.updateEloScore(loser.getUserId(), GameConstants.GAME_VEGAS, eloChange);
                            }
                        }
                        
                        broadcastVegasGameState(game, "vegas_game_over");
                        broadcastSystemMessage(game, "게임 종료! 최종 결과가 나왔습니다.", "system");
                        game.getPlayers().forEach(p -> sessionToGameIdMap.remove(p.getSession().getId()));
                        vegasGames.remove(gameId);
                    } else {
                        game.startNewRound();
                        broadcastVegasGameState(game, "new_round_started");
                        broadcastSystemMessage(game, game.getRound() + "번째 라운드가 시작되었습니다.", "system");
                        requestDiceRoll(game.getCurrentPlayer());
                    }
                } else {
                    game.nextPlayerTurn();
                    broadcastVegasGameState(game, "next_turn");
                    requestDiceRoll(game.getCurrentPlayer());
                }
            }
        }
    }

    private void handleChatMessage(WebSocketSession session, Object payload) throws IOException {
        if (!(payload instanceof Map)) { /* ... */ return; }
        @SuppressWarnings("unchecked")
        Map<String, String> data = (Map<String, String>) payload;
        String gameId = data.get("gameId");
        String message = data.get("message");
        String senderId = (String) session.getAttributes().get("userId");

        VegasGame game = vegasGames.get(gameId);
        if (game == null) { return; }

        User sender = userService.findByLoginId(senderId);
        if (sender == null) { return; }

        Map<String, Object> messagePayload = new HashMap<>();
        messagePayload.put("sender", sender.getNickname());
        messagePayload.put("message", message);
        messagePayload.put("className", "");
        messagePayload.put("rankInfo", userService.getUserRankDetails(sender.getCurrent_points()));

        synchronized (game) {
            game.getPlayers().forEach(p -> {
                try {
                    sendMessage(p.getSession(), "new_message", messagePayload);
                } catch (IOException e) {
                    log.error("[VEGAS] Error sending chat message to player {}: {}", p.getUserId(), e);
                }
            });
        }
        log.info("[VEGAS] Chat message in game {}. {}: {}", gameId, sender.getNickname(), message);
    }

    private void sendMessage(WebSocketSession session, String action, Object payload) throws IOException {
        if (!session.isOpen()) return;
        Map<String, Object> message = new HashMap<>();
        message.put("action", action);
        message.put("payload", payload);
        session.sendMessage(new TextMessage(objectMapper.writeValueAsString(message)));
    }

    private void broadcastVegasGameState(VegasGame game, String action) {
        Map<String, Object> gameStatePayload = new HashMap<>();
        gameStatePayload.put("gameId", game.getGameId());
        gameStatePayload.put("round", game.getRound());
        gameStatePayload.put("activeCasinos", game.getActiveCasinos());
        gameStatePayload.put("casinoMoney", game.getCasinoMoney());
        gameStatePayload.put("placedDiceByCasino", game.getPlacedDiceByCasino().entrySet().stream()
                .collect(Collectors.toMap(
                        Map.Entry::getKey,
                        entry -> entry.getValue().stream()
                                .map(pd -> Map.of(
                                        "userId", pd.getUserId(),
                                        "diceValue", pd.getDiceValue(),
                                        "count", pd.getCount()
                                ))
                                .collect(Collectors.toList())
                )));
        Player currentPlayer = game.getCurrentPlayer();
        gameStatePayload.put("currentRolledDice", currentPlayer != null ? currentPlayer.getRolledDiceThisTurn().stream().map(Dice::getValue).collect(Collectors.toList()) : new ArrayList<>());
        gameStatePayload.put("currentPlayerNickname", currentPlayer != null ? currentPlayer.getNickname() : null);
        gameStatePayload.put("playerTurnUserId", currentPlayer != null ? currentPlayer.getUserId() : null);
        
        List<Map<String, Object>> playerInfoList = new ArrayList<>();
        for (Player player : game.getPlayers()) {
            Map<String, Object> playerInfo = new HashMap<>();
            User user = userService.getUserProfile(player.getUserId());
            
            playerInfo.put("nickname", player.getNickname());
            playerInfo.put("userId", player.getUserId());
            playerInfo.put("score", player.getScore());
            playerInfo.put("diceInHandCount", player.getDiceInHand().size());
            playerInfo.put("rolledDiceThisTurn", player.getRolledDiceThisTurn().stream().map(Dice::getValue).collect(Collectors.toList()));
            if(user != null) {
            	playerInfo.put("rankInfo", userService.getUserRankDetails(user.getCurrent_points()));
            }
            playerInfoList.add(playerInfo);
        }
        gameStatePayload.put("players", playerInfoList);

        game.getPlayers().forEach(p -> {
            try {
                sendMessage(p.getSession(), action, gameStatePayload);
            } catch (IOException e) {
                log.error("[VEGAS] Error broadcasting game state to player {}: {}", p.getUserId(), e.getMessage());
            }
        });
    }

    private void broadcastSystemMessage(VegasGame game, String message, String className) {
        Map<String, String> messagePayload = new HashMap<>();
        messagePayload.put("sender", "시스템");
        messagePayload.put("message", message);
        messagePayload.put("className", className);

        game.getPlayers().forEach(p -> {
            try {
                sendMessage(p.getSession(), "new_message", messagePayload);
            } catch (IOException e) {
                log.error("[VEGAS] Error broadcasting system message to player {}", p.getUserId(), e);
            }
        });
    }

    private void requestDiceRoll(Player player) throws IOException {
        if (player != null) {
            sendMessage(player.getSession(), "request_dice_roll", Map.of("message", "주사위를 굴려주세요!"));
        }
    }
}