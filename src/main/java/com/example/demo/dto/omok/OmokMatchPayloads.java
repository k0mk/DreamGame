package com.example.demo.dto.omok;

import lombok.Data;

public class OmokMatchPayloads {

    @Data
    public static class JoinMatchmakingPayload {
        private String userId;
        private int bet;
    }

    @Data
    public static class MatchFoundConfirmPayload {
        private String roomId; // This will be the pendingMatchId
        private String opponentNickname;
        private int opponentElo;
        private int betAmount;
    }

    @Data
    public static class MatchActionPayload {
        private String userId;
        private String roomId; // This will be the pendingMatchId
    }
    
    @Data
    public static class CancelMatchmakingPayload {
    	private String userId;
    }
}
