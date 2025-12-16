package com.example.demo.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.demo.config.GameConstants;
import com.example.demo.dao.GameMapper;
import com.example.demo.dto.GameRankingDto;
import com.example.demo.dto.RpsChoice;
import com.example.demo.dto.User;

@Service
public class GamesServiceImpl implements GamesService {
	
	private final PointService pointservice;
	private final GameMapper gameMapper;
	private final UserService userService;

	public GamesServiceImpl(PointService pointservice, GameMapper gameMapper, UserService userService) {
		this.pointservice = pointservice;
		this.gameMapper = gameMapper;
		this.userService = userService;
	}
	
	@Override
    public RpsChoice getComputerChoice() {
        return RpsChoice.getRandomChoice();
    }

	String calculateWinner(RpsChoice player, RpsChoice computer) {
        if (player == computer) {
        	return GameConstants.RESULT_DRAW;
        }
        switch (player) {
            case SCISSORS:
                return (computer == RpsChoice.PAPER) ? GameConstants.RESULT_WIN : GameConstants.RESULT_LOSE;
            case ROCK:
                return (computer == RpsChoice.SCISSORS) ? GameConstants.RESULT_WIN : GameConstants.RESULT_LOSE;
            case PAPER:
                return (computer == RpsChoice.ROCK) ? GameConstants.RESULT_WIN : GameConstants.RESULT_LOSE;
            default:
                return GameConstants.RESULT_ERROR;
        }
    }

	@Override
    public String determineWinner(long userId, RpsChoice player, RpsChoice computer) {
    	String result = calculateWinner(player, computer);
        
        if (GameConstants.RESULT_ERROR.equals(result)) {
            return result;
        }
        
        gameMapper.upsertGameRank(userId, GameConstants.GAME_RPS, result);
    		
    	return result;
    }
    
    @Override
    @Transactional
    public void updatePoint(long userId, int bet, String result) {
        User user = userService.getUserProfile(userId);
        if (user == null) {
            return;
        }
        int currentPoints = user.getCurrent_points();
        int pointChange = 0;
        String txType = null;

        if (GameConstants.RESULT_WIN.equals(result)) {
            pointChange = bet / 2; // Profit
            txType = GameConstants.TX_WIN;
        } else if (GameConstants.RESULT_LOSE.equals(result)) {
            pointChange = -bet; // Loss
            txType = GameConstants.TX_SPEND; // Using SPEND for clarity
        } else if (GameConstants.RESULT_DRAW.equals(result)) {
            pointChange = 0;
            txType = GameConstants.TX_DRAW;
        }
        
        if (txType != null) {
            int newPoints = currentPoints + pointChange;
            // Only update user points if there's a change
            if (pointChange != 0) {
                pointservice.updateuserPoint(userId, pointChange);
            }
            // Log the transaction, amount is the absolute change
            pointservice.updatePoint(userId, Math.abs(pointChange), newPoints, "가위바위보 게임", txType, GameConstants.GAME_RPS);
        }
    }
    
	@Override
	@Transactional
    public void addRewardPoints(long userId, int amount, String description) {
        User user = userService.getUserProfile(userId);
        if (user == null) {
            // Cannot grant points to a non-existent user
            return;
        }
		int currentPoints = user.getCurrent_points();
        int newBalance = currentPoints + amount;
        
        pointservice.updateuserPoint(userId, amount);
        
        pointservice.updatePoint(
            userId, 
            amount, 
            newBalance, 
            description,
            GameConstants.TX_EARN,
            null
        );
    }

	@Override
	public List<GameRankingDto> getGameRanking(String gameName, int limit, int offset) {
		List<GameRankingDto> rankings = gameMapper.getGameRanking(gameName, limit, offset);
		
		// N+1 Query has been fixed in the mapper, now just process the DTOs
		for (int i = 0; i < rankings.size(); i++) {
			GameRankingDto entry = rankings.get(i);
			entry.setRank(offset + i + 1);
			entry.setRank_info(userService.getUserRankDetails(entry.getCurrent_points()));
		}
		
		return rankings;
	} 
	
	@Override
	public List<String> getGameNames() {
		return gameMapper.getGameNames();
	}
}