package com.example.demo.dto.omok;

import lombok.Data;

// 웹소켓 통신을 위한 기본 메시지 구조
@Data
public class GameMessage {
    private String action; // 예: "create_room", "join_room", "place_stone"
    private Object payload; // 실제 데이터 (JSON 형태)
}
