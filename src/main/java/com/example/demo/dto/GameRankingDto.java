package com.example.demo.dto;

import lombok.Data;

@Data
public class GameRankingDto {
    // DB에서 직접 조회
    private String nickname;
    private long user_id;
    private String game_name;
    private int win_count;
    private int lose_count;
    private int draw_count;
    private int current_points;
    private RankInfo rank_info;

    // 서비스 로직에서 계산하여 채울 필드
    private int rank;
    private double win_rate;
}
