package com.example.demo.config;

public final class GameConstants {

    // Game Names
    public static final String GAME_RPS = "가위바위보";
    public static final String GAME_OMOK = "omok";
    public static final String GAME_VEGAS = "vegas";

    // Game Results
    public static final String RESULT_WIN = "승리";
    public static final String RESULT_LOSE = "패배";
    public static final String RESULT_DRAW = "무승부";
    public static final String RESULT_ERROR = "Error";
    
    // Transaction Types
    public static final String TX_WIN = "WIN";
    public static final String TX_BET = "BET";
    public static final String TX_SPEND = "SPEND";
    public static final String TX_EARN = "EARN";
    public static final String TX_DRAW = "DRAW";

    private GameConstants() {
        // Prevent instantiation
    }
}
