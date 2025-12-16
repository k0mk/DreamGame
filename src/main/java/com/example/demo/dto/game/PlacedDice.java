package com.example.demo.dto.game;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class PlacedDice {
    private Long userId;
    private int diceValue; // 주사위 값
    private int count;     // 해당 주사위 값의 개수
}
