package com.example.demo.service;

import java.util.List;

import com.example.demo.dto.GameRankingDto;
import com.example.demo.dto.RpsChoice;

public interface GamesService{

	RpsChoice getComputerChoice();

	String determineWinner(long userId, RpsChoice playerChoice, RpsChoice computerChoice);

	void addRewardPoints(long userId, int amount, String description);

	List<GameRankingDto> getGameRanking(String gameName, int limit, int offset);

	List<String> getGameNames();

	void updatePoint(long userId, int bet, String result);

} 
