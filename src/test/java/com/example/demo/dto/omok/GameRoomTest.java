package com.example.demo.dto.omok;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.web.socket.WebSocketSession;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
public class GameRoomTest {

    @Mock
    private WebSocketSession session1;
    @Mock
    private WebSocketSession session2;

    private GameRoom gameRoom;

    @BeforeEach
    void setUp() {
        when(session1.getId()).thenReturn("session1");
        when(session2.getId()).thenReturn("session2");
        gameRoom = new GameRoom(100, session1);
        gameRoom.addPlayer(session2);
    }

    @Test
    void testPlaceStone_Valid() {
        boolean placed = gameRoom.placeStone(0, 0, session1);
        assertThat(placed).isTrue();
        assertThat(gameRoom.getBoard()[0][0]).isEqualTo(1); // Player 1's stone
    }

    @Test
    void testPlaceStone_Invalid_NotYourTurn() {
        boolean placed = gameRoom.placeStone(0, 0, session2);
        assertThat(placed).isFalse();
        assertThat(gameRoom.getBoard()[0][0]).isEqualTo(0);
    }

    @Test
    void testPlaceStone_Invalid_NotEmpty() {
        gameRoom.placeStone(0, 0, session1); // Player 1 places a stone
        gameRoom.switchTurn(); // Switch to player 2
        boolean placed = gameRoom.placeStone(0, 0, session2); // Player 2 tries to place on the same spot
        assertThat(placed).isFalse();
        assertThat(gameRoom.getBoard()[0][0]).isEqualTo(1);
    }

    @Test
    void testSwitchTurn_TwoPlayers() {
        assertThat(gameRoom.getCurrentPlayer()).isEqualTo(session1);
        gameRoom.switchTurn();
        assertThat(gameRoom.getCurrentPlayer()).isEqualTo(session2);
        gameRoom.switchTurn();
        assertThat(gameRoom.getCurrentPlayer()).isEqualTo(session1);
    }

    @Test
    void testCheckWin_Horizontal() {
        int[][] board = gameRoom.getBoard();
        board[0][0] = 1;
        board[0][1] = 1;
        board[0][2] = 1;
        board[0][3] = 1;
        board[0][4] = 1;
        assertThat(gameRoom.checkWin(4, 0)).isTrue();
    }

    @Test
    void testCheckWin_Vertical() {
        int[][] board = gameRoom.getBoard();
        board[0][0] = 1;
        board[1][0] = 1;
        board[2][0] = 1;
        board[3][0] = 1;
        board[4][0] = 1;
        assertThat(gameRoom.checkWin(0, 4)).isTrue();
    }

    @Test
    void testCheckWin_Diagonal_DownRight() {
        int[][] board = gameRoom.getBoard();
        board[0][0] = 2;
        board[1][1] = 2;
        board[2][2] = 2;
        board[3][3] = 2;
        board[4][4] = 2;
        assertThat(gameRoom.checkWin(4, 4)).isTrue();
    }
    
    @Test
    void testCheckWin_Diagonal_UpRight() {
        int[][] board = gameRoom.getBoard();
        board[4][0] = 1;
        board[3][1] = 1;
        board[2][2] = 1;
        board[1][3] = 1;
        board[0][4] = 1;
        assertThat(gameRoom.checkWin(4, 0)).isTrue();
    }

    @Test
    void testCheckWin_NoWin() {
        int[][] board = gameRoom.getBoard();
        board[0][0] = 1;
        board[0][1] = 1;
        board[0][2] = 2;
        board[0][3] = 1;
        board[0][4] = 1;
        assertThat(gameRoom.checkWin(4, 0)).isFalse();
    }
}
