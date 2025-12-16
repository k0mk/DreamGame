<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="pageTitle" value="생각의 방"/>
<%@include file="/WEB-INF/views/common/header.jsp" %> 
    <style>
        /* 기본 배경 및 텍스트 스타일 */
        body {
            background: #0a0a23; /* 밤하늘색 배경 */
            color: white;
            overflow: hidden; 
            height: 100vh;
            margin: 0;
            display: flex;
            flex-direction: column;
            justify-content: center;
            align-items: center;
            font-family: Arial, sans-serif;
        }
        
		.header {
			position: fixed;
    		top: 0px;
		}
        /* 눈꽃 스타일 (이전과 동일) */
        #snow-container {
            position: absolute;
            top: 0;
            left: 0;
            width: 100%;
            height: 100%;
            pointer-events: none;
            z-index: 10;
        }

        .snowflake {
            position: absolute;
            top: -10px;
            color: #fff;
            font-size: 15px;
            opacity: 0.8;
            pointer-events: none;
        }

        @keyframes fall {
            to {
                transform: translateY(100vh);
                opacity: 0.2;
            }
        }
        
        /* 🚩 수정 2: 메시지를 화면 중앙에 고정하고 숨기는 초기 스타일 */
        #reward-message-display {
            position: fixed; /* 뷰포트 기준으로 중앙에 고정 */
            top: 50%;
            left: 50%;
            transform: translate(-50%, -50%); /* 정확히 중앙 정렬 */
            background-color: rgba(220, 220, 220, 0.9); /* 연한 그레이 배경 (투명도) */
            color: #333; /* 어두운 글자색 */
            padding: 20px 40px;
            border-radius: 10px;
            box-shadow: 0 4px 15px rgba(0, 0, 0, 0.5);
            opacity: 0; /* 초기에는 완전히 투명하게 숨김 */
            z-index: 100;
            transition: opacity 0.5s ease-in-out; /* 페이드인/아웃 전환 효과 */
        }
        
        #reward-message-display h2 {
            margin: 0;
            font-size: 1.8em;
            color: inherit;
        }
    </style>
</head>

    <div id="snow-container"></div>
    
    <div class="content" style="z-index: 20;">
        <p>페이지에 머무는 동안 10초마다 포인트 10.</p>
        <div id="status-message"></div>
    </div>
    
    <%-- 🚩 수정 3: 포인트 메시지를 띄울 전용 영역 (숨겨져 있음) --%>
    <div id="reward-message-display">
        <h2 id="reward-text"></h2>
    </div>
    
<script>
    // 🚩 jQuery가 로드된 후 코드가 실행되도록 보장
    $(document).ready(function() { 
        
        // --- 0. 변수 정의 및 초기화 ---
        const numberOfSnowflakes = 10; // 🚩 변수 정의
        const snowContainer = document.getElementById('snow-container');
        const snowflakeTypes = ['❄️', '❅', '❆', '✶', '✨', '⭐']; 
        
        const statusMessage = $('#status-message'); // 하단 로그 메시지
        const rewardDisplay = $('#reward-message-display'); // 중앙 메시지 컨테이너
        const rewardText = $('#reward-text'); // 중앙 메시지 텍스트


        // --- 1. 눈꽃 생성 로직 ---
        for (let i = 0; i < numberOfSnowflakes; i++) {
            const flake = document.createElement('div');
            flake.classList.add('snowflake');
            
            // 눈꽃 배열에서 무작위로 하나 선택하여 적용
            const randomFlake = snowflakeTypes[Math.floor(Math.random() * snowflakeTypes.length)];
            flake.innerHTML = randomFlake; 

            // 무작위 위치, 속도, 딜레이 설정
            const startX = Math.random() * 1920; 
            const duration = Math.random() * 10 + 5; // 5s ~ 15s
            const delay = Math.random() * 5; // 0s ~ 10s

            flake.style.left = startX + 'px';
            flake.style.animationDuration = duration + 's';
            flake.style.animationDelay = delay + 's';
            flake.style.animationName = 'fall';
            flake.style.animationTimingFunction = 'linear';
            flake.style.animationIterationCount = 'infinite';

            snowContainer.appendChild(flake);
        }

        // --- 2. 메시지 애니메이션 함수 ---
        function showRewardMessage(message) {
            rewardText.text(message);
            
            // 0. 초기 상태 설정 (opacity: 0, display: block)
            rewardDisplay.css({ 'opacity': 0, 'display': 'block' }); 
               
            // 1. 0.5초 동안 서서히 나타나게 (Fade In)
            rewardDisplay.animate({ opacity: 1 }, 500); 

            // 2. 3초 대기 후 사라지게 예약
            setTimeout(() => {
                // 3. 1초 동안 서서히 사라지게 (Fade Out)
                rewardDisplay.animate({ opacity: 0 }, 1000, function() {
                    $(this).hide(); 
                });
            }, 3000); // 3초 대기
        }

        // --- 3. 10초마다 동작 수행 로직 (jQuery) ---
        function performAction() {
            
            $.ajax({
                url: '/games/10sec',
                type: 'POST',
                contentType: 'application/json',
                dataType: 'json',
                
                success: function(data) {
                    // currentPoint의 불필요한 '/' 문자 제거 및 서버 응답 확인
                    const currentPoint = data.currentPoint || '조회 불가'; 
                    const rewardMessage = `+10 🪙 포인트 획득! (현재 \${currentPoint}점)`; // 🚩 '/' 제거 및 '점' 추가
                    
                    showRewardMessage(rewardMessage); 

                    statusMessage.html(`<strong>🎊 보상 획득! (현재 포인트: \${currentPoint}점)</strong>`);
                    console.log('포인트 지급 성공:', data);
                },
                
                error: function(xhr, status, error) {
                    const errorMessage = xhr.responseJSON ? xhr.responseJSON.message : status + ": " + error;
                    statusMessage.html(`<strong style="color: red;">❌ 보상 획득 실패: ${errorMessage}</strong>`);
                    console.error('AJAX 에러:', errorMessage);
                }
            });
        }

        // 10000 밀리초(ms) = 10초마다 performAction 함수를 실행합니다.
        const intervalId = setInterval(performAction, 10000);

        // 페이지를 떠날 때 인터벌 해제 (메모리 누수 방지)
        $(window).on('beforeunload', function() {
            clearInterval(intervalId);
            console.log("인터벌 해제됨.");
        });
    }); // 🚩 $(document).ready() 끝
    </script>
<%@ include file="../common/footer.jsp" %>