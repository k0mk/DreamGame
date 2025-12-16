package com.example.demo.dao;

import com.example.demo.dto.Log;
import com.example.demo.dto.User;

import java.time.LocalDateTime;
import java.util.List;

import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface UserMapper {

	@Update("""
    		<script>
    		    UPDATE USERS
    		    <set>
    		        <if test="points != null">
    		            current_points = current_points + #{points},
    		        </if>
    		        updated_at = NOW()
    		    </set>
    		    WHERE user_id = #{user_id}
    		</script>
    		""")
	void updatePoints(@Param("user_id") long user_id, @Param("points") Integer points);

	@Update("""
    		<script>
    		    UPDATE USERS
    		    <set>
    		        <if test="points != null">
    		            current_points = current_points - #{points},
    		        </if>
    		        updated_at = NOW()
    		    </set>
    		    WHERE user_id = #{user_id}
    		</script>
    		""")
	void deductPoints(@Param("user_id") long user_id, @Param("points") Integer points);

	@Select("""
			SELECT *
				FROM USERS
				WHERE user_id = #{user_id}
			""")
    User findById(@Param("user_id") long user_id);

    @Insert("INSERT INTO USERS (id, nickname, current_points, created_at, updated_at, last_attendance_date) " +
            "VALUES (#{id}, #{nickname}, #{current_points}, #{created_at}, #{updated_at}, #{last_attendance_date})")
    void insertUser(User user);
    
    @Insert("INSERT INTO TRANSACTION_LOG (user_id, transaction_type, amount, balance_after_transaction, description, transaction_date) " +
            "VALUES (#{user_id}, #{transaction_type}, #{amount}, #{balance_after_transaction}, #{description}, NOW())")
    void insertLog(Log log);

    @Update("UPDATE USERS SET nickname = #{nickname}, updated_at = NOW() WHERE user_id = #{user_id}")
    void updateUser(User user); // This method is not used for password or email verification, so it's fine

    @Select("""
    		SELECT *
    			FROM USERS
    			WHERE id = #{email}
    		""")
    User findByEmail(@Param("email") String email);

    @Select("""
    		SELECT transaction_id AS transaction_id
                ,   user_id AS user_id
    			,	transaction_type AS transaction_type
    			,	amount AS amount
    			,	balance_after_transaction AS balance_after_transaction
    			,	description AS description
                ,   related_game AS related_game
    			,	transaction_date AS transaction_date
    			FROM TRANSACTION_LOG
    			WHERE user_id = #{user_id}
    			ORDER BY transaction_date desc
    			LIMIT #{limit} OFFSET #{offset}
    		""")
	List<Log> getUserGameLog(@Param("user_id") long user_id, @Param("limit") int limit, @Param("offset") int offset);

    @Select("""
    		SELECT *
    			from USERS
    			ORDER BY current_points desc
    			LIMIT #{limit} OFFSET #{offset}
    		""")
	List<User> getUsersByPoints(@Param("limit") int limit, @Param("offset") int offset);

    @Select("""
    		SELECT *
    			FROM USERS
    			WHERE nickname = #{nickname}
    		""")
    User findByNickname(@Param("nickname") String nickname);

    @Update("UPDATE USERS SET nickname = #{new_nickname}, updated_at = NOW() WHERE user_id = #{user_id}")
    void changeNickname(@Param("user_id") long user_id, @Param("new_nickname") String new_nickname);

    @Delete("DELETE FROM USERS WHERE user_id = #{user_id}")
    void deleteUser(@Param("user_id") long user_id);

    @Update("UPDATE USERS SET email_verification_code = #{code} WHERE id = #{email}")
    void updateVerificationCode(@Param("email") String email, @Param("code") String code);

    @Update("UPDATE USERS SET password = #{password}, email_verification_code = NULL WHERE id = #{email}")
    void updatePassword(@Param("email") String email, @Param("password") String password);

    @Update("""
            UPDATE USERS
            SET last_attendance_date = #{last_attendance_date},
                updated_at = NOW()
            WHERE user_id = #{user_id}
            """)
    void updateLastAttendanceDate(@Param("user_id") long user_id, @Param("last_attendance_date") LocalDateTime last_attendance_date);
    
    @Select("""
            SELECT *
            FROM USERS
            WHERE user_id = #{user_id}
            FOR UPDATE
            """)
    User selectUserForUpdate(@Param("user_id") long user_id);
}