package com.example.demo.dto.game;

import lombok.Data;
import org.springframework.web.socket.WebSocketSession;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

@Data
public class VegasGame {
    private final String gameId;
    private final List<Player> players;
    private int currentPlayerIndex;
    private int round; // 현재 라운드 (총 4라운드)
    private final Map<Integer, List<Integer>> casinoMoney; // 카지노 번호별 돈 리스트 (여러 장 가능)
    private final Map<Integer, List<PlacedDice>> placedDiceByCasino; // 카지노 번호별 놓인 주사위 (플레이어 정보 포함)
    private final Random random = new Random();
    private final int activeCasinos;
    private final int betAmount;

    // Constructor
    public VegasGame(List<Player> initialPlayers, int betAmount) {
        this.gameId = UUID.randomUUID().toString();
        this.players = new ArrayList<>(initialPlayers);
        this.betAmount = betAmount;
        this.currentPlayerIndex = 0;
        this.round = 0; // 1라운드부터 시작
        this.casinoMoney = new ConcurrentHashMap<>();
        this.placedDiceByCasino = new ConcurrentHashMap<>();
        this.activeCasinos = (players.size() >= 4) ? 6 : players.size() + 2;
        initializeGameStructure();
    }

    private void initializeGameStructure() {
        // 카지노 1번부터 6번까지 초기화
        for (int i = 1; i <= 6; i++) {
            casinoMoney.put(i, new ArrayList<>());
            placedDiceByCasino.put(i, new ArrayList<>());
        }
    }

    public void startNewRound() {
        this.round++;
        this.currentPlayerIndex = 0; // 첫 번째 플레이어부터 시작

        // 각 플레이어에게 주사위 8개씩 지급 및 초기화
        for (Player player : players) {
            player.resetDiceForRound(); // Player 클래스에 resetDiceForRound 메소드 추가
        }

        // 카지노 돈 및 놓인 주사위 초기화 및 채우기
        for (int i = 1; i <= 6; i++) {
            casinoMoney.get(i).clear();
            placedDiceByCasino.get(i).clear();
        }
        refillCasinos();
    }

    public void refillCasinos() {
        List<Integer> bills = new ArrayList<>(Arrays.asList(10000, 20000, 30000, 40000, 50000, 60000, 70000, 80000, 90000));
        Collections.shuffle(bills, random);

        // 1. 각 활성 카지노에 지폐를 하나씩 배분
        for (int i = 1; i <= this.activeCasinos; i++) {
            if (!bills.isEmpty()) {
                casinoMoney.get(i).add(bills.remove(0));
            }
        }

        // 2. 남은 지폐가 $50,000 이상인 카지노가 나올 때까지 배분
        while (!bills.isEmpty()) {
            boolean allCasinosSufficient = true;
            for (int i = 1; i <= this.activeCasinos; i++) {
                int total = casinoMoney.get(i).stream().mapToInt(Integer::intValue).sum();
                if (total < 50000) {
                    allCasinosSufficient = false;
                    break;
                }
            }
            if (allCasinosSufficient) {
                break;
            }

            for (int i = 1; i <= this.activeCasinos; i++) {
                if (!bills.isEmpty()) {
                    casinoMoney.get(i).add(bills.remove(0));
                } else {
                    break;
                }
            }
        }
        
        // 각 카지노의 지폐를 내림차순으로 정렬
        for (int i = 1; i <= this.activeCasinos; i++) {
            Collections.sort(casinoMoney.get(i), Collections.reverseOrder());
        }
    }

    public Player getCurrentPlayer() {
        if (players.isEmpty()) return null;
        return players.get(currentPlayerIndex);
    }

    // 현재 플레이어의 주사위를 굴리고, 굴린 주사위 목록을 업데이트
    public List<Dice> rollCurrentPlayerDice() {
        Player currentPlayer = getCurrentPlayer();
        if (currentPlayer == null) {
            return Collections.emptyList();
        }
        
        // 플레이어가 가진 주사위 중 굴려지지 않은 주사위만 굴림 (VegasGame 룰)
        List<Dice> rolled = currentPlayer.rollDice(); // Player DTO에서 굴리고 결과를 리턴하도록
        return rolled;
    }
    
    // 특정 카지노에 특정 값의 주사위들을 배치
    public boolean placeDice(Long userId, int casinoNumber, int diceValue) {
        Player currentPlayer = getCurrentPlayer();
        if (currentPlayer == null || !currentPlayer.getUserId().equals(userId)) {
            return false; // 현재 턴 플레이어가 아님
        }
        
        // 플레이어가 이번 턴에 굴린 주사위 중에 해당 diceValue가 있는지 확인
        long count = currentPlayer.getRolledDiceThisTurn().stream()
                .filter(d -> d.getValue() == diceValue)
                .count();

        if (count == 0) {
            return false; // 해당 값의 주사위가 없음
        }

        // 해당 값의 주사위를 모두 currentPlayer.getRolledDiceThisTurn()에서 제거하고 placedDiceByCasino에 추가
        List<Dice> removedDice = currentPlayer.getRolledDiceThisTurn().stream()
                .filter(d -> d.getValue() == diceValue)
                .collect(Collectors.toList());
        
        currentPlayer.getRolledDiceThisTurn().removeAll(removedDice); // 굴린 주사위 목록에서 제거

        PlacedDice placed = new PlacedDice(userId, diceValue, (int)count);
        placedDiceByCasino.get(casinoNumber).add(placed);

        return true;
    }
    
    // 현재 라운드가 종료되었는지 (모든 플레이어가 주사위를 모두 배치했는지)
    public boolean isRoundOver() {
        for (Player player : players) {
            if (!player.getDiceInHand().isEmpty() || !player.getRolledDiceThisTurn().isEmpty()) { 
                return false; // 손에 주사위가 남아있거나 굴렸지만 아직 배치하지 않은 주사위가 있으면 라운드 미종료
            }
        }
        return true;
    }

    // 라운드 종료 시 점수 계산 및 돈 분배
    public void endRound() {
        for (int casinoNum = 1; casinoNum <= this.activeCasinos; casinoNum++) {
            List<PlacedDice> diceOnCasino = placedDiceByCasino.get(casinoNum);
            List<Integer> moneyBills = casinoMoney.get(casinoNum);

            if (diceOnCasino.isEmpty() || moneyBills.isEmpty()) {
                casinoMoney.get(casinoNum).clear();
                continue;
            }

            // 플레이어별 주사위 개수 집계 (이 카지노에 놓인 모든 주사위)
            Map<Long, Integer> casinoPlayerDiceCounts = new HashMap<>();
            for (PlacedDice pd : diceOnCasino) {
                casinoPlayerDiceCounts.merge(pd.getUserId(), pd.getCount(), Integer::sum);
            }

            Collections.sort(moneyBills, Collections.reverseOrder()); // 높은 돈부터 분배

            Map<Long, Integer> currentEligiblePlayersDiceCounts = new HashMap<>(casinoPlayerDiceCounts); // 돈 분배 과정에서 변경될 맵
            
            for (int i = 0; i < moneyBills.size(); i++) {
                final Integer currentBill = moneyBills.get(i); // CAPTURE 'bill' into a final variable
                
                if (currentEligiblePlayersDiceCounts.isEmpty()) { 
                    break;
                }

                // 현재 돈을 받을 수 있는 플레이어들 중에서 승자 찾기
                List<Long> highestDicePlayers = getHighestDicePlayers(currentEligiblePlayersDiceCounts);
                
                if (highestDicePlayers.size() == 1) { // 단독 승자
                    Long winnerId = highestDicePlayers.get(0);
                    
                    // Directly find player and set score without stream and lambda for this part
                    for (Player p : players) {
                        if (p.getUserId().equals(winnerId)) {
                            p.setScore(p.getScore() + currentBill); // Use 'currentBill' directly
                            break;
                        }
                    }
                    currentEligiblePlayersDiceCounts.remove(winnerId);
                } else { // 동점자가 여러 명 -> 동점자 모두 이 돈을 받을 수 없음
                    for (Long tiedPlayerId : highestDicePlayers) {
                        currentEligiblePlayersDiceCounts.remove(tiedPlayerId);
                    }
                }
            }
            casinoMoney.get(casinoNum).clear(); // 돈 분배 완료 후 카지노 돈 비우기
        }
    }
    
    // 카지노에서 가장 많은 주사위를 놓은 플레이어(들)을 찾는 헬퍼 메소드
    // 이 메소드는 맵을 변경하지 않고, 가장 많은 주사위를 놓은 플레이어 ID 리스트를 반환합니다.
    private List<Long> getHighestDicePlayers(Map<Long, Integer> playerDiceCounts) {
        if (playerDiceCounts.isEmpty()) return Collections.emptyList();

        int maxDice = 0;
        for (int count : playerDiceCounts.values()) {
            if (count > maxDice) {
                maxDice = count;
            }
        }

        final int finalMaxDice = maxDice; // <<< FIX: Capture maxDice into a final variable

        return playerDiceCounts.entrySet().stream()
                .filter(entry -> entry.getValue() == finalMaxDice) // Use finalMaxDice here
                .map(Map.Entry::getKey)
                .collect(Collectors.toList());
    }

    // 라스베가스 게임 종료 조건 (총 4라운드 진행)
    public boolean isGameOver() {
        return round >= 4; // 4라운드 종료 시 게임 종료
    }

    // 최종 점수 계산 (라운드 종료 시 이미 점수 계산되므로 여기서는 최종 승자 결정)
    public void calculateFinalScores() {
        players.sort(Comparator.comparingInt(Player::getScore).reversed());
        // 여기서는 추가 점수 계산 없이 정렬만 합니다.
    }

    public boolean isGameStarted() {
        return round > 0;
    }

    // 다음 플레이어 턴으로 변경
    public void nextPlayerTurn() {
        currentPlayerIndex = (currentPlayerIndex + 1) % players.size();
    }
}