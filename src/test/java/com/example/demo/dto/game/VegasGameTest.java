package com.example.demo.dto.game;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.web.socket.WebSocketSession;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
public class VegasGameTest {

    @Mock
    private WebSocketSession session1;
    @Mock
    private WebSocketSession session2;
    @Mock
    private WebSocketSession session3;

    private Player player1;
    private Player player2;
    private Player player3;
    private VegasGame game;

    @BeforeEach
    void setUp() {
        // Mock WebSocketSessions to have unique IDs
        when(session1.getId()).thenReturn("session1");
        when(session2.getId()).thenReturn("session2");
        when(session3.getId()).thenReturn("session3");

        player1 = new Player("Player1", 1L, session1);
        player2 = new Player("Player2", 2L, session2);
        player3 = new Player("Player3", 3L, session3);
        
        List<Player> players = new ArrayList<>(Arrays.asList(player1, player2, player3));
        game = new VegasGame(players, 100);
    }

    @ParameterizedTest
    @ValueSource(ints = {2, 3, 4, 5})
    void testStartNewRound_WithVariablePlayers(int playerCount) {
        // 1. Setup
        List<Player> players = new ArrayList<>();
        for (int i = 1; i <= playerCount; i++) {
            WebSocketSession mockSession = mock(WebSocketSession.class);
            when(mockSession.getId()).thenReturn("session" + i);
            players.add(new Player("Player" + i, (long)i, mockSession));
        }
        VegasGame localGame = new VegasGame(players, 100);

        // 2. Action
        localGame.startNewRound();

        // 3. Assertions
        assertThat(localGame.getRound()).isEqualTo(1);
        
        for (Player player : localGame.getPlayers()) {
            assertThat(player.getDiceInHand().size()).isEqualTo(8);
        }

        long expectedActiveCasinos = (playerCount >= 4) ? 6 : playerCount + 2;
        long actualActiveCasinos = localGame.getCasinoMoney().values().stream().filter(list -> !list.isEmpty()).count();
        
        assertThat(actualActiveCasinos).isEqualTo(expectedActiveCasinos);
    }

    @Test
    void testNextPlayerTurn() {
        game.startNewRound();
        assertThat(game.getCurrentPlayer()).isEqualTo(player1);

        game.nextPlayerTurn();
        assertThat(game.getCurrentPlayer()).isEqualTo(player2);

        game.nextPlayerTurn();
        assertThat(game.getCurrentPlayer()).isEqualTo(player3);

        game.nextPlayerTurn();
        assertThat(game.getCurrentPlayer()).isEqualTo(player1);
    }

    @Test
    void testPlaceDice_Valid() {
        game.startNewRound();
        Player currentPlayer = game.getCurrentPlayer(); // player1

        currentPlayer.getRolledDiceThisTurn().clear();
        currentPlayer.getRolledDiceThisTurn().add(new Dice(3));
        currentPlayer.getRolledDiceThisTurn().add(new Dice(3));
        currentPlayer.getRolledDiceThisTurn().add(new Dice(4));

        boolean placed = game.placeDice(currentPlayer.getUserId(), 3, 3);

        assertThat(placed).isTrue();
        List<PlacedDice> diceOnCasino3 = game.getPlacedDiceByCasino().get(3);
        assertThat(diceOnCasino3).hasSize(1);
        assertThat(diceOnCasino3.get(0).getUserId()).isEqualTo(currentPlayer.getUserId());
        assertThat(diceOnCasino3.get(0).getCount()).isEqualTo(2);
        
        assertThat(currentPlayer.getRolledDiceThisTurn().stream().anyMatch(d -> d.getValue() == 3)).isFalse();
        assertThat(currentPlayer.getRolledDiceThisTurn().size()).isEqualTo(1);
    }

    @Test
    void testPlaceDice_Invalid_NotRolled() {
        game.startNewRound();
        Player currentPlayer = game.getCurrentPlayer();

        currentPlayer.getRolledDiceThisTurn().clear();
        currentPlayer.getRolledDiceThisTurn().add(new Dice(1));
        currentPlayer.getRolledDiceThisTurn().add(new Dice(2));

        boolean placed = game.placeDice(currentPlayer.getUserId(), 5, 5);

        assertThat(placed).isFalse();
        assertThat(game.getPlacedDiceByCasino().get(5)).isEmpty();
    }

    @Test
    void testRoundEndScoring_SimpleWinner() {
        game.startNewRound();
        
        game.getCasinoMoney().get(1).clear();
        game.getCasinoMoney().get(1).add(50000);
        
        game.getPlacedDiceByCasino().get(1).add(new PlacedDice(player1.getUserId(), 1, 3));
        game.getPlacedDiceByCasino().get(1).add(new PlacedDice(player2.getUserId(), 1, 2));

        game.endRound();

        assertThat(player1.getScore()).isEqualTo(50000);
        assertThat(player2.getScore()).isEqualTo(0);
        assertThat(player3.getScore()).isEqualTo(0);
    }
    
    @Test
    void testRoundEndScoring_Tie() {
        game.startNewRound();
        
        game.getCasinoMoney().get(2).clear();
        game.getCasinoMoney().get(2).addAll(Arrays.asList(60000, 30000));
        
        game.getPlacedDiceByCasino().get(2).add(new PlacedDice(player1.getUserId(), 2, 3));
        game.getPlacedDiceByCasino().get(2).add(new PlacedDice(player2.getUserId(), 2, 3));
        game.getPlacedDiceByCasino().get(2).add(new PlacedDice(player3.getUserId(), 2, 2));

        game.endRound();

        assertThat(player3.getScore()).isEqualTo(30000);
        assertThat(player1.getScore()).isZero();
        assertThat(player2.getScore()).isZero();
    }

    @Test
    void testIsGameOver() {
        // With the logic `round >= 4`, the check happens after round 4 is complete.
        game.startNewRound(); // round 1
        assertThat(game.isGameOver()).isFalse();

        game.startNewRound(); // round 2
        assertThat(game.isGameOver()).isFalse();

        game.startNewRound(); // round 3
        assertThat(game.isGameOver()).isFalse();
        
        // At the END of round 3, isGameOver is false. The handler starts round 4.
        game.startNewRound(); // round 4
        // At the END of round 4, isGameOver should be true.
        assertThat(game.isGameOver()).isTrue();
    }

    @Test
    void testActiveCasinosField() {
        // 2 players -> 4 casinos
        List<Player> players2 = new ArrayList<>(Arrays.asList(player1, player2));
        VegasGame game2 = new VegasGame(players2, 100);
        assertThat(game2.getActiveCasinos()).isEqualTo(4);

        // 3 players -> 5 casinos
        List<Player> players3 = new ArrayList<>(Arrays.asList(player1, player2, player3));
        VegasGame game3 = new VegasGame(players3, 100);
        assertThat(game3.getActiveCasinos()).isEqualTo(5);

        // 4 players -> 6 casinos
        List<Player> players4 = new ArrayList<>(Arrays.asList(player1, player2, player3, new Player("P4", 4L, mock(WebSocketSession.class))));
        VegasGame game4 = new VegasGame(players4, 100);
        assertThat(game4.getActiveCasinos()).isEqualTo(6);
        
        // 5 players -> 6 casinos
        List<Player> players5 = new ArrayList<>(Arrays.asList(player1, player2, player3, new Player("P4", 4L, mock(WebSocketSession.class)), new Player("P5", 5L, mock(WebSocketSession.class))));
        VegasGame game5 = new VegasGame(players5, 100);
        assertThat(game5.getActiveCasinos()).isEqualTo(6);
    }

    @Test
    void testEndRound_DoesNotScoreInactiveCasinos() {
        // 1. Setup a 2-player game (which has 4 active casinos)
        List<Player> players = new ArrayList<>(Arrays.asList(player1, player2));
        VegasGame twoPlayerGame = new VegasGame(players, 100);
        twoPlayerGame.startNewRound();

        // 2. Place dice and money in an *inactive* casino (e.g., casino 5)
        twoPlayerGame.getCasinoMoney().get(5).add(100000); // Add money to casino 5
        twoPlayerGame.getPlacedDiceByCasino().get(5).add(new PlacedDice(player1.getUserId(), 5, 3));

        // 3. Call endRound
        twoPlayerGame.endRound();

        // 4. Assert that player1's score is still 0, because casino 5 should not be scored
        assertThat(player1.getScore()).isZero();
        assertThat(player2.getScore()).isZero();
    }
}
