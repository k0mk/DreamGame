package com.example.demo.controller;

import com.example.demo.dto.Log;
import com.example.demo.util.Req;
import com.example.demo.dto.ResultData;
import com.example.demo.dto.User;
import com.example.demo.service.GamesService;
import com.example.demo.service.UserService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

import java.util.List;

@Controller
public class UserController {

    private final UserService userService;
    private final GamesService gamesService;
    private static final Logger log = LoggerFactory.getLogger(UserController.class);

    public UserController(UserService userService, GamesService gamesService) {
        this.userService = userService;
        this.gamesService = gamesService;
    }

    private User getLoginedUser(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return null;
        }
        Object principal = authentication.getPrincipal();
        if (principal instanceof OAuth2User) {
            OAuth2User oauthUser = (OAuth2User) principal;
            String email = oauthUser.getAttribute("email");
            if (email != null) {
                return userService.findByLoginId(email);
            }
        }
        return null;
    }

    // --- 페이지 이동 (GET) ---

    @GetMapping("/")
    public String home(Authentication authentication, Model model) {
        User loginedUser = getLoginedUser(authentication);
        if (loginedUser != null) {
            model.addAttribute("nick_name", loginedUser.getNickname());
            model.addAttribute("current_points", loginedUser.getCurrent_points());
            model.addAttribute("showAttendanceModal", userService.canReceiveAttendancePoints(loginedUser.getUser_id()));
        }
        return "home/main";
    }

    @GetMapping("/member/profile")
    public String profilePage(Authentication authentication, Model model) {
        User loginedUser = getLoginedUser(authentication);
        if (loginedUser == null) {
            return "redirect:/";
        }
        model.addAttribute("id", loginedUser.getId());
        model.addAttribute("nick_name", loginedUser.getNickname());
        model.addAttribute("point", loginedUser.getCurrent_points());
        model.addAttribute("rankInfo", userService.getUserRankDetails(loginedUser.getCurrent_points()));
        model.addAttribute("showAttendanceModal", userService.canReceiveAttendancePoints(loginedUser.getUser_id()));
        return "member/profile";
    }
    
    @GetMapping("/member/rank")
    public String rankPage(Model model) {
    	List<String> gameNames = gamesService.getGameNames();
    	model.addAttribute("gameNames", gameNames);
    	return "member/rank";
    }

    @GetMapping("/member/settings")
    public String settingsPage(Authentication authentication, Model model) {
        User loginedUser = getLoginedUser(authentication);
        if (loginedUser == null) {
            return "redirect:/";
        }
        model.addAttribute("nick_name", loginedUser.getNickname());
        model.addAttribute("showAttendanceModal", userService.canReceiveAttendancePoints(loginedUser.getUser_id()));
        return "member/settings";
    }

    @GetMapping("/member/logout")
    public String logoutUser(Req req) {
        req.logout();
        return "redirect:/"; // 로그아웃 후 메인 페이지로
    }

    // --- AJAX 요청 처리 ---

    @PostMapping("/member/change-nickname")
    @ResponseBody
    public ResponseEntity<ResultData> changeNickname(Authentication authentication, @RequestParam("new_nickname") String new_nickname) {
        User loginedUser = getLoginedUser(authentication);
        if (loginedUser == null) {
            return new ResponseEntity<>(new ResultData<>("F-1", "로그인이 필요합니다."), HttpStatus.UNAUTHORIZED);
        }
        ResultData result = userService.changeNickname(loginedUser.getUser_id(), new_nickname);
        return new ResponseEntity<>(result, result.isSuccess() ? HttpStatus.OK : HttpStatus.BAD_REQUEST);
    }
    
    @PostMapping("/member/delete-account")
    @ResponseBody
    public ResponseEntity<ResultData> deleteAccount(Authentication authentication, Req req) {
        User loginedUser = getLoginedUser(authentication);
        if (loginedUser == null) {
            return new ResponseEntity<>(new ResultData<>("F-1", "로그인이 필요합니다."), HttpStatus.UNAUTHORIZED);
        }
        ResultData result = userService.deleteUser(loginedUser.getUser_id());

        if (result.isSuccess()) {
            req.logout();
        }

        return new ResponseEntity<>(result, result.isSuccess() ? HttpStatus.OK : HttpStatus.BAD_REQUEST);
    }

    @PostMapping("/api/transactions/logs")
    @ResponseBody
    public ResultData<List<Log>> getTransactionLogs(Authentication authentication,
            @RequestParam(defaultValue = "20") int limit, 
            @RequestParam(defaultValue = "0") int offset) {
        User loginedUser = getLoginedUser(authentication);
        if (loginedUser == null) {
            return new ResultData<>("F-1", "로그인이 필요합니다.", null);
        }
        List<Log> logs = userService.getUserGameLog(loginedUser.getUser_id(), limit, offset);
        
        return new ResultData<List<Log>>("S-1", "성공", logs);
        	
    }

    @PostMapping("/member/attendance")
    @ResponseBody
    public ResponseEntity<ResultData<User>> claimAttendancePoints(Authentication authentication) {
        User loginedUser = getLoginedUser(authentication);
        if (loginedUser == null) {
            return new ResponseEntity<>(new ResultData<>("F-1", "로그인이 필요합니다."), HttpStatus.UNAUTHORIZED);
        }
        ResultData<User> result = userService.receiveAttendancePoints(loginedUser.getUser_id());
        return new ResponseEntity<>(result, result.isSuccess() ? HttpStatus.OK : HttpStatus.BAD_REQUEST);
    }
}