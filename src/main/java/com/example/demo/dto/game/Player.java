package com.example.demo.dto.game;

import lombok.Data;
import org.springframework.web.socket.WebSocketSession;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

@Data
public class Player {
    private String nickname;
    private Long userId;
    private transient WebSocketSession session; // 세션은 직렬화하지 않음
    private int score;
    private List<Dice> diceInHand; // 플레이어가 가지고 있는 주사위 (이번 라운드에 굴려야 할/굴린 주사위)
    private List<Dice> rolledDiceThisTurn; // 이번 턴에 굴린 주사위 (배치 대기 중)

    public Player(String nickname, Long userId, WebSocketSession session) {
        this.nickname = nickname;
        this.userId = userId;
        this.session = session;
        this.score = 0;
        this.diceInHand = new ArrayList<>();
        this.rolledDiceThisTurn = new ArrayList<>();
        // 초기화 시 주사위는 VegasGame에서 resetDiceForRound를 호출할 때 지급
    }

    public void resetDiceForRound() {
        diceInHand.clear();
        for(int i = 0; i < 8; i++) {
            diceInHand.add(new Dice(0)); // 8개의 빈 주사위 (값 0)
        }
        rolledDiceThisTurn.clear();
    }

    // 플레이어가 가진 모든 주사위를 굴림
    public List<Dice> rollDice() {
        Random rand = new Random();
        rolledDiceThisTurn.clear(); // 이전 굴린 주사위는 초기화
        
        for (Dice dice : diceInHand) {
            dice.setValue(rand.nextInt(6) + 1); // 1-6 값
            rolledDiceThisTurn.add(dice);
        }
        diceInHand.clear(); // 모든 주사위를 굴렸으므로 손에서 비움
        return rolledDiceThisTurn;
    }

    // 특정 값의 주사위를 굴린 주사위 목록에서 제거
    public void removeRolledDice(int diceValue) {
        rolledDiceThisTurn.removeIf(d -> d.getValue() == diceValue);
    }
    
    // 더 이상 굴릴 주사위가 남아있지 않은지 (라스베가스 룰: 한 번 굴리면 모두 굴림)
    public boolean hasMoreDiceToRoll() {
        return !diceInHand.isEmpty();
    }
    
    // 현재 턴에 굴린 주사위 중 배치할 주사위가 남아있는지
    public boolean hasRolledDiceToPlace() {
        return !rolledDiceThisTurn.isEmpty();
    }
}