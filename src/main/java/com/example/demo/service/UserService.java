package com.example.demo.service;

import java.util.List;

import com.example.demo.dto.Log;
import com.example.demo.dto.RankInfo;
import com.example.demo.dto.ResultData;
import com.example.demo.dto.User;

import jakarta.servlet.http.HttpSession;

public interface UserService {
    ResultData<User> register(User user); // Keep register for OAuth user creation
    User getUserProfile(long user_id);
    boolean checkEmailExists(String email);
    User findByLoginId(String login_id);
    void updateUserPoints(String email, int points);
    List<Log> getUserGameLog(long user_id, int limit, int offset);
    RankInfo getUserRankDetails(int points);
    List<User> getUsersByPoints(int limit, int offset);
    ResultData changeNickname(long user_id, String new_nickname);
    ResultData deleteUser(long user_id);
    ResultData<User> receiveAttendancePoints(long userId);
    boolean canReceiveAttendancePoints(long userId);
    // Removed password-related methods
    // Removed email verification methods (sendVerificationEmail, verifyEmailCode)
    // Removed password reset methods (sendPasswordResetCode, resetPassword)
}
