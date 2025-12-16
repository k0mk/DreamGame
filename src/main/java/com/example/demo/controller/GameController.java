package com.example.demo.controller;

import com.example.demo.dto.*;
import com.example.demo.service.GamesService;
import com.example.demo.service.UserService;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Controller
public class GameController {
	
	private final GamesService gamesService;
	private final UserService userService;

	public GameController(GamesService gamesService, UserService userService) {
		this.gamesService = gamesService;
		this.userService = userService;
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

	 
	@GetMapping("/games/rpsGame")
    public String rpsGame(Authentication authentication, Model model) {
		User loginedUser = getLoginedUser(authentication);
		if (loginedUser != null) {
			model.addAttribute("point", loginedUser.getCurrent_points());
			model.addAttribute("loginedUser", loginedUser);
			model.addAttribute("loginedUserRankInfo", userService.getUserRankDetails(loginedUser.getCurrent_points()));
		}
        return "games/rpsGame";
    }
	
	@GetMapping("/games/remind")
	public String remind() {
		return "games/remind";
	}

	@GetMapping("/games/{gameName}")
	public String game(@PathVariable("gameName") String gameName, 
						@RequestParam(defaultValue = "100") int bet,
						Authentication authentication, Model model) {
		User loginedUser = getLoginedUser(authentication);
        if (loginedUser == null) {
            return "redirect:/";
        }
		model.addAttribute("loginedUser", loginedUser);
		model.addAttribute("loginedUserRankInfo", userService.getUserRankDetails(loginedUser.getCurrent_points()));
		model.addAttribute("gameName", gameName);
		model.addAttribute("bet", bet);
		return "games/" + gameName;
	}

	// --- 기능 구현 (POST) ---
	
	//생각의 방
	@PostMapping("/games/10sec")
	@ResponseBody
	public Map<String, Object> giveTimeReward(Authentication authentication) {
        User loginedUser = getLoginedUser(authentication);
        if (loginedUser == null) {
            Map<String, Object> response = new HashMap<>();
            response.put("status", "F-1");
            response.put("message", "로그인이 필요합니다.");
            return response;
        }
        long userId = loginedUser.getUser_id();
        
        gamesService.addRewardPoints(
            userId, 
            10, 
            "10초 페이지 체류 보상"
        );
        
        User updatedUser = userService.getUserProfile(userId);
        int point = (updatedUser != null) ? updatedUser.getCurrent_points() : loginedUser.getCurrent_points();
        		
        Map<String, Object> response = new HashMap<>();
        response.put("status", "S-1");
        response.put("message", "보상 지급 완료");
        response.put("reward", 10);
        response.put("currentPoint", point);
        
        return response;
    }
	
    // 가위바위보 게임 실행
    @PostMapping("/rpsPlay")
    @ResponseBody
    public ResultData<RpsResultDto> playGame(Authentication authentication, String playerChoiceStr, int bet) {
    	        try {
    	        	User loginedUser = getLoginedUser(authentication);
    	        	if (loginedUser == null) {
    	        		return new ResultData<>("F-0", "로그인이 필요합니다.");
					}
                    long userId = loginedUser.getUser_id();

    	            RpsChoice playerChoice = RpsChoice.valueOf(playerChoiceStr.toUpperCase());
    	            
    	            RpsChoice computerChoice = gamesService.getComputerChoice();
    	            
    	            String winType = gamesService.determineWinner(userId, playerChoice, computerChoice);
    	            
    	            gamesService.updatePoint(userId, bet, winType);
    	            
    	            User updatedUser = userService.getUserProfile(userId);
            		int newPoints = (updatedUser != null) ? updatedUser.getCurrent_points() : 0;
    	            
    	            RpsResultDto resultData = new RpsResultDto(computerChoice, newPoints);
    	            
    	            return new ResultData<RpsResultDto>("S-1", winType, resultData);
    	            
    	        } catch (IllegalArgumentException e) {
    	            return new ResultData<>("F-1", "유효하지 않은 선택입니다.");
    	        } catch (Exception e) {
    	            e.printStackTrace();
    	            return new ResultData<>("F-2", "게임 처리 중 오류가 발생했습니다.");
    	        }
	    }
	    
    	@GetMapping("/api/ranking/{gameName}")
        @ResponseBody
            public ResultData<List<GameRankingDto>> getGameRanking(
                    @PathVariable("gameName") String gameName,
                    @RequestParam(defaultValue = "20") int limit,
                    @RequestParam(defaultValue = "0") int offset,
                    @RequestParam(required = false) String grade) { 
                
                List<GameRankingDto> ranking = gamesService.getGameRanking(gameName, limit, offset);
                
                if (grade != null && !grade.isEmpty()) {
                    ranking = ranking.stream()
                                     .filter(dto -> dto.getRank_info() != null && dto.getRank_info().getName().equalsIgnoreCase(grade))
                                     .collect(Collectors.toList());
                }
        
                if (ranking.isEmpty()) {
                    return new ResultData<>("F-1", "더 이상 랭킹 정보가 없습니다.", ranking);
                } else {
                    return new ResultData<>("S-1", "성공", ranking);
                }
            }    
    	@GetMapping("/api/ranking/points")
        @ResponseBody
        public ResultData<List<RankedUserDto>> getPointsRanking(
                @RequestParam(defaultValue = "20") int limit,
                @RequestParam(defaultValue = "0") int offset,
                @RequestParam(required = false) String grade) {
    
            List<User> users = userService.getUsersByPoints(limit, offset);
            List<RankedUserDto> rankedUsers = new java.util.ArrayList<>();
    
            for (User user : users) {
                RankInfo rankInfo = userService.getUserRankDetails(user.getCurrent_points());
                
                if (grade == null || grade.isEmpty() || rankInfo.getName().equalsIgnoreCase(grade)) {
                    rankedUsers.add(new RankedUserDto(
                        user.getUser_id(),
                        user.getId(),
                        user.getNickname(),
                        user.getCurrent_points(),
                        rankInfo
                    ));
                }
            }
            
            if (rankedUsers.isEmpty()) {
                return new ResultData<>("F-1", "더 이상 랭킹 정보가 없습니다.", rankedUsers);
            } else {
                return new ResultData<>("S-1", "성공", rankedUsers);
            }
        }
    }
