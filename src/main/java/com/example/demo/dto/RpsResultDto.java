// 예시: com.example.demo.dto.RpsResultDto.java

package com.example.demo.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class RpsResultDto {
    private RpsChoice computerChoice;
    private int newPoints; // 갱신된 사용자의 최종 포인트
}