package com.example.demo.service;

import org.springframework.stereotype.Service;

import com.example.demo.dao.PointMapper;

import lombok.RequiredArgsConstructor;

@Service
public class PointService{

	private final PointMapper pointMapper;

	public PointService(PointMapper pointMapper) {
		this.pointMapper = pointMapper;
	}

	public void updatePoint(Long userId, int bet, int point, String game, String type, String gameId) {
		pointMapper.insertPoint(userId, bet, point, game, type, gameId);
	}

	public void updateuserPoint(Long userId, int point) {
		pointMapper.updateuserPoint(userId, point);
	}
}
