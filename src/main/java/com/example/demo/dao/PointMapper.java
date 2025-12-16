package com.example.demo.dao;

import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface PointMapper {

	@Insert("""
			INSERT INTO TRANSACTION_LOG 
			SET
			    user_id = #{userId},
			    transaction_type = #{type},                -- 거래 유형: 베팅
			    amount = #{bet},                            -- 베팅 금액
			    balance_after_transaction = #{point},   -- 베팅 후 최종 잔액 (500 - 100)
			    description = #{game},
			    related_game = #{gameId},                    -- 관련 게임 코드
			    transaction_date = NOW();
			""")
	void insertPoint(Long userId, int bet, int point, String game, String type, String gameId);

	@Update("""
			UPDATE USERS
				SET current_points = current_points + #{point}
				WHERE user_id = #{userId}
			""")
	void updateuserPoint(Long userId, int point);

}
