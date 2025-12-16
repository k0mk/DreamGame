package com.example.demo.service;

import com.example.demo.dao.UserMapper;
import com.example.demo.dto.Log;
import com.example.demo.dto.RankInfo;
import com.example.demo.dto.ResultData;
import com.example.demo.dto.User;
import jakarta.servlet.http.HttpSession;
import org.springframework.context.annotation.Lazy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.LocalDate;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.Random;

import java.util.regex.Pattern;

@Service
public class UserServiceImpl implements UserService {

    private final UserMapper userMapper;
    private final BCryptPasswordEncoder bCryptPasswordEncoder;
    private final EmailService emailService;
    private final PointService pointService;

    public UserServiceImpl(UserMapper userMapper, @Lazy BCryptPasswordEncoder bCryptPasswordEncoder, EmailService emailService, PointService pointService) {
        this.userMapper = userMapper;
        this.bCryptPasswordEncoder = bCryptPasswordEncoder;
        this.emailService = emailService;
        this.pointService = pointService;
    }

    // 비밀번호 복잡성 검사를 위한 정규식
    // 최소 8자, 하나 이상의 문자, 하나의 숫자 및 하나의 특수 문자 포함
    private static final Pattern PASSWORD_PATTERN =
            Pattern.compile("^(?=.*[A-Za-z])(?=.*\\d)(?=.*[@$!%*#?&])[A-Za-z\\d@$!%*#?&]{8,}$");

    private boolean isValidPassword(String password) {
        return PASSWORD_PATTERN.matcher(password).matches();
    }

    /**
     * 사용자 로그인 처리
     * @param id 사용자 이메일
     * @param password 사용자 비밀번호
     * @return ResultData (성공/실패 정보 및 User 객체 포함)
     */
    public ResultData<User> login(String id, String password) {
        User user = userMapper.findByEmail(id);

        if (user == null) {
            return new ResultData<>("F-1", "존재하지 않는 이메일입니다.");
        }


        if (!bCryptPasswordEncoder.matches(password, user.getPassword())) {
            return new ResultData<>("F-3", "비밀번호가 일치하지 않습니다.");
        }

        return new ResultData<>("S-1", "로그인 성공", user);
    }




    /**

     * 신규 사용자 회원가입

     * @param user 회원가입 정보

     * @return ResultData (성공/실패 정보 포함)

     */

    @Override

    public ResultData<User> register(User user) {

        User existingUser = userMapper.findByEmail(user.getId());

        if (existingUser != null) {

            return new ResultData<>("F-1", "이미 존재하는 이메일입니다.");

        }



        // 비밀번호 정책 검사

        if (!isValidPassword(user.getPassword())) {

            return new ResultData<>("F-2", "비밀번호는 8자 이상이어야 하며, 영문, 숫자, 특수문자를 모두 포함해야 합니다.");

        }



        user.setPassword(bCryptPasswordEncoder.encode(user.getPassword())); // 비밀번호 암호화

        user.setCurrent_points(1000); // 기본 포인트 1000점 지급

                user.setCreated_at(LocalDateTime.now());

                user.setUpdated_at(LocalDateTime.now());

                user.setLast_attendance_date(null); // Initialize last attendance date to null

                user.setEmailVerificationCode(null); // 가입 완료 후 인증 코드 초기화

        user.setEmailVerified(true); // 이메일 인증 완료 상태



        try {

            userMapper.insertUser(user);

            return new ResultData<>("S-1", "회원가입이 성공적으로 완료되었습니다.", user);

        } catch (Exception e) {

            e.printStackTrace();

            return new ResultData<>("F-3", "회원가입 중 오류가 발생했습니다.");

        }

    }



    @Override

    public User getUserProfile(long user_id) {

        return userMapper.findById(user_id);

    }



    @Override

    public boolean checkEmailExists(String email) {

        return userMapper.findByEmail(email) != null;

    }



    /**

     * 회원가입을 위한 이메일 인증 코드 발송 (세션 기반)

     * @param email 인증받을 이메일

     * @param session HttpSession 객체

     */

    public void sendVerificationEmail(String email, HttpSession session) {

        // 6자리 랜덤 인증 코드 생성

        Random random = new Random();

        String verificationCode = String.valueOf(100000 + random.nextInt(900000));



        // 세션에 이메일과 인증 코드 저장 (유효 시간 5분)

        session.setAttribute("emailForVerification", email);

        session.setAttribute("verificationCode", verificationCode);

        session.setMaxInactiveInterval(5 * 60);



        // 이메일 전송

        String subject = "회원가입 이메일 인증";

        String text = "인증 코드: " + verificationCode + "\n\n5분 이내에 입력해주세요.";

        emailService.sendVerificationEmail(email, subject, text);

    }



    public boolean verifyEmailCode(String email, String code, HttpSession session) {

        String storedEmail = (String) session.getAttribute("emailForVerification");

        String storedCode = (String) session.getAttribute("verificationCode");



        if (storedEmail != null && storedEmail.equals(email) && storedCode != null && storedCode.equals(code)) {

            session.removeAttribute("verificationCode");

            session.setAttribute("emailVerifiedStatus", true); // 세션에 인증 완료 상태 저장

            return true;

        }

        return false;

    }



    @Override

    public User findByLoginId(String loginId) {

        return userMapper.findByEmail(loginId);

    }



    @Override

    public void updateUserPoints(String email, int points) {

        User user = userMapper.findByEmail(email);

        if (user != null) {

            userMapper.updatePoints(user.getUser_id(), points);

        }

    }



	@Override

    public List<Log> getUserGameLog(long user_id, int limit, int offset) {

        return userMapper.getUserGameLog(user_id, limit, offset);

    }

	

	    @Override

	    public RankInfo getUserRankDetails(int points) {

	        if (points >= 5000000) {

	            return new RankInfo("Diamond", "#FF00FF", true); // 다이아몬드

	        } else if (points >= 3000000) {

	            return new RankInfo("Platinum", "#39FF14", true); // 플래티넘

	        } else if (points >= 1000000) {

	            return new RankInfo("Gold", "#FFC72C", false); // 골드

	        } else if (points >= 500000) {

	            return new RankInfo("Silver", "#00BFFF", false); // 실버

	        } else {

	            return new RankInfo("Bronze", "#AAAAAA", false); // 브론즈

	        }

	    }

	    

	    @Override

	    public List<User> getUsersByPoints(int limit, int offset) {

	    	return userMapper.getUsersByPoints(limit, offset);

	    }



    /**

     * 비밀번호 재설정을 위한 인증 코드 발송

     * @param email 재설정 대상 이메일

     * @return ResultData (성공/실패 정보 포함)

     */

    public ResultData sendPasswordResetCode(String email) {

        User user = userMapper.findByEmail(email);

        if (user == null) {

            return new ResultData("F-1", "존재하지 않는 이메일입니다.");

        }



        // 6자리 랜덤 인증 코드 생성

        Random random = new Random();

        String verificationCode = String.valueOf(100000 + random.nextInt(900000));



        // DB에 코드 업데이트

        userMapper.updateVerificationCode(email, verificationCode);



        // 이메일 전송

        String subject = "비밀번호 재설정 인증 코드";

        String text = "인증 코드: " + verificationCode;

        emailService.sendVerificationEmail(email, subject, text);



        return new ResultData("S-1", "인증 코드가 발송되었습니다.");

    }



    /**

     * 비밀번호 재설정 처리

     * @param email 재설정 대상 이메일

     * @param code 인증 코드

     * @param newPassword 새 비밀번호

     * @return ResultData (성공/실패 정보 포함)

     */

    public ResultData resetPassword(String email, String code, String newPassword) {

        User user = userMapper.findByEmail(email);



        if (user == null) {

            return new ResultData("F-1", "존재하지 않는 이메일입니다.");

        }



        if (user.getEmailVerificationCode() == null || !user.getEmailVerificationCode().equals(code)) {

            return new ResultData("F-2", "인증 코드가 올바르지 않습니다.");

        }



        // 비밀번호 정책 검사

        if (!isValidPassword(newPassword)) {

            return new ResultData<>("F-3", "비밀번호는 8자 이상이어야 하며, 영문, 숫자, 특수문자를 모두 포함해야 합니다.");

        }



        // 새 비밀번호 암호화

        String encodedNewPassword = bCryptPasswordEncoder.encode(newPassword);



        // 비밀번호 업데이트 및 인증 코드 초기화

        userMapper.updatePassword(email, encodedNewPassword);



        return new ResultData("S-1", "비밀번호가 성공적으로 변경되었습니다.");

    }

    @Override
    public ResultData changeNickname(long user_id, String new_nickname) {
        userMapper.changeNickname(user_id, new_nickname);
        return new ResultData("S-1", "닉네임이 변경되었습니다.");
    }

    @Override
    public ResultData deleteUser(long user_id) {
        userMapper.deleteUser(user_id);
        return new ResultData("S-1", "회원탈퇴가 완료되었습니다.");
    }

    @Override
    @Transactional
    public ResultData<User> receiveAttendancePoints(long userId) {
        User user = userMapper.selectUserForUpdate(userId); // 비관적 락을 걸고 사용자 정보 조회

        if (user == null) {
            return new ResultData<>("F-1", "존재하지 않는 사용자입니다.");
        }

        LocalDateTime today = LocalDateTime.now().toLocalDate().atStartOfDay(); // 오늘의 시작 (자정)

        if (user.getLast_attendance_date() != null && !user.getLast_attendance_date().isBefore(today)) {
            return new ResultData<>("F-2", "이미 오늘 출석 포인트를 받으셨습니다.");
        }

        int pointsToEarn = 1000;
        pointService.updateuserPoint(userId, pointsToEarn); // 포인트 지급
        userMapper.updateLastAttendanceDate(userId, LocalDateTime.now()); // 마지막 출석일 업데이트

        User updatedUser = userMapper.findById(userId); 
        pointService.updatePoint(userId, pointsToEarn, updatedUser.getCurrent_points(), "출석체크", "EARN", "ATTENDANCE");

        return new ResultData<>("S-1", "출석체크가 완료되어 1000포인트를 받으셨습니다.", updatedUser);
    }

    @Override
    public boolean canReceiveAttendancePoints(long userId) {
        User user = userMapper.findById(userId);
        if (user == null) {
            return false;
        }

        LocalDateTime today = LocalDateTime.now().toLocalDate().atStartOfDay(); // 오늘의 시작 (자정)

        if (user.getLast_attendance_date() != null && !user.getLast_attendance_date().isBefore(today)) {
            return false; // 이미 오늘 출석함
        }

        return true; // 오늘 출석 가능
    }
}



