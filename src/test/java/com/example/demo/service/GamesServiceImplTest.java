package com.example.demo.service;

import com.example.demo.dao.GameMapper;
import com.example.demo.dto.RpsChoice;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;

@ExtendWith(MockitoExtension.class)
public class GamesServiceImplTest {

    @Mock
    private PointService pointService;
    @Mock
    private GameMapper gameMapper;
    @Mock
    private UserService userService;

    private GamesServiceImpl gamesService;

    @BeforeEach
    void setUp() {
        gamesService = new GamesServiceImpl(pointService, gameMapper, userService);
    }

    @ParameterizedTest
    @CsvSource({
            "ROCK, SCISSORS, 승리",
            "ROCK, PAPER, 패배",
            "ROCK, ROCK, 무승부",
            "PAPER, ROCK, 승리",
            "PAPER, SCISSORS, 패배",
            "PAPER, PAPER, 무승부",
            "SCISSORS, PAPER, 승리",
            "SCISSORS, ROCK, 패배",
            "SCISSORS, SCISSORS, 무승부"
    })
    void testCalculateWinner(RpsChoice playerChoice, RpsChoice computerChoice, String expectedResult) {
        String result = gamesService.calculateWinner(playerChoice, computerChoice);
        assertThat(result).isEqualTo(expectedResult);
    }
}
