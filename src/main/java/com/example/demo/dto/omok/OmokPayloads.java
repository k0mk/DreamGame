package com.example.demo.dto.omok;

import lombok.Data;

public class OmokPayloads {

    @Data
    public static class CreateRoomPayload {
        private int bet;
        private String userId;
    }

    @Data
    public static class JoinRoomPayload {
        private String roomId;
        private String userId;
    }

    @Data
    public static class PlaceStonePayload {
        private String roomId;
        private String userId;
        private int x;
        private int y;
    }

}
