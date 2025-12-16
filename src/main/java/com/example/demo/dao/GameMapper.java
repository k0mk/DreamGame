package com.example.demo.dao;

import java.util.List;

import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import com.example.demo.dto.GameRankingDto;
import com.example.demo.dto.User;
import com.example.demo.config.GameConstants;

@Mapper
public interface GameMapper {

	@Insert("""
			<script>
			INSERT INTO game_ranking (user_id, game_name, win_count, lose_count, draw_count, playtime)
			VALUES (#{userId}, #{gameCode},
				<choose>
					<when test="result == '승리'">1, 0, 0, 1</when>
					<when test="result == '패배'">0, 1, 0, 1</when>
					<when test="result == '무승부'">0, 0, 1, 1</when>
					<otherwise>0, 0, 0, 0</otherwise>
				</choose>
			)
			ON DUPLICATE KEY UPDATE
				playtime = playtime + 1,
				win_count = win_count + IF(#{result} = '승리', 1, 0),
				lose_count = lose_count + IF(#{result} = '패배', 1, 0),
				draw_count = draw_count + IF(#{result} = '무승부', 1, 0)
			</script>
			""")
	void upsertGameRank(Long userId, String gameCode, String result);

	@Select("""
			<script>
			SELECT
			    U.nickname,
			    U.user_id,
				U.current_points,
			    GR.game_name AS game_name,
			    GR.win_count AS win_count,
			    GR.lose_count AS lose_count,
				GR.draw_count AS draw_count,
			    CASE
			        WHEN (GR.win_count + GR.lose_count) = 0 THEN 0
			        ELSE (GR.win_count * 100.0 / (GR.win_count + GR.lose_count))
			    END AS win_rate
			FROM
			    game_ranking AS GR
			INNER JOIN
			    USERS AS U ON GR.user_id = U.user_id
			WHERE
			    GR.game_name = #{gameName}
			ORDER BY
			    win_rate DESC,
			    GR.win_count DESC
			LIMIT #{limit} OFFSET #{offset}
			</script>
			""")
	List<GameRankingDto> getGameRanking(String gameName, int limit, int offset);

	@Select("""
			SELECT DISTINCT game_name
			FROM game_ranking
			ORDER BY game_name
			""")
	List<String> getGameNames();

	@Select("""
			SELECT
			    user_id,
			    id,
			    nickname,
			    current_points
			FROM USERS
			ORDER BY current_points DESC
			LIMIT #{limit} OFFSET #{offset}
			""")
	List<User> getUsersByPoints(int limit, int offset);

	@Select("""
			SELECT elo_score
			FROM game_ranking
			WHERE user_id = #{userId} AND game_name = #{gameName}
			""")
	Integer findEloByUserIdAndGameName(long userId, String gameName);

	@Update("""
			UPDATE game_ranking
			SET elo_score = elo_score + #{eloChange}
			WHERE user_id = #{userId} AND game_name = #{gameName}
			""")
	void updateEloScore(Long userId, String gameName, int eloChange);
}
