package com.example.demo.dto;

public enum RpsChoice {
    ROCK, PAPER, SCISSORS;

    // 컴퓨터의 무작위 선택을 위한 메서드
    public static RpsChoice getRandomChoice() {
        RpsChoice[] values = RpsChoice.values();
        int index = new java.util.Random().nextInt(values.length);
        System.out.println(values[index]);
        return values[index];
    }
}