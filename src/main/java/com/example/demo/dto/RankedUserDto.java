package com.example.demo.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class RankedUserDto {
    private long user_id;
    private String id; // 사용자 로그인 이메일
    private String nickname;
    private int current_points;
    private RankInfo rankInfo;
}
