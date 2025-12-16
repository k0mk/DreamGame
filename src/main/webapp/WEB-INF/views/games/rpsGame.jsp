<%@page import="com.example.demo.dto.User"%>
<%@ page language="java" contentType="text/html; charset=UTF-8"%>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="pageTitle" value="rspGames"/>
<%@include file="/WEB-INF/views/common/header.jsp" %>
<script src="/resource/js/basic.js"></script>
<link rel="stylesheet" href="/resource/css/rank-styles.css">
<script>
$(function() {
    
    // 1. DOM 요소 캐싱 (Caching DOM Elements)
    // jQuery 셀렉터를 사용하여 HTML 요소들을 변수에 저장합니다.
    // 이렇게 하면 코드가 더 빠르고 가독성이 높아집니다 (DOM 접근 최소화).
    const bettingInput = $('#betting-point'); // 베팅 금액 입력 필드 (#betting-point)
    const resultMessage = $('#result-message'); // 게임 결과를 표시할 메시지 영역 (#result-message)
    const computerChoiceDisplay = $('#computer-choice'); // 컴퓨터의 선택을 표시할 영역 (#computer-choice)
    const currentPointDisplay = $('#current-point'); // 베팅 박스 옆 현재 포인트 표시 영역 (#current-point)
    const playButtons = $('footer .btn'); // 바위/보/가위 버튼들 (AJAX 요청을 트리거함)
    const playerScoreDisplay = $('#player-score'); // ⚠️ HTML에서 #player-score 요소를 가져옵니다.
	
    setupBettingLimit(); 
    
    // --- 게임 플레이 함수 (jQuery AJAX 요청) ---
    function sendPlayRequest(playerChoice) {
        
        // 2. 입력 값 가져오기
        // 베팅 입력 필드에서 현재 값을 가져와 정수형(Integer)으로 변환합니다.
        const betAmount = parseInt(bettingInput.val());

        // 3. UI 피드백 및 버튼 비활성화
        // 사용자가 요청을 보냈음을 시각적으로 알리고, 중복 클릭을 방지하기 위해 버튼을 비활성화합니다.
        
        // 가위바위보 버튼들을 비활성화합니다.
        playButtons.prop('disabled', true); 
        
        // 결과 메시지 영역을 '게임 처리 중...'으로 변경하고, 스타일(클래스)을 경고(bg-warning) 스타일로 변경합니다.
        resultMessage.text('게임 처리 중...')
                     .removeClass() // 기존 스타일을 모두 제거하고
                     .addClass('text-xl font-bold mb-2 text-center text-primary-content bg-warning rounded-box p-2 shadow-lg w-full'); // 새로운 스타일을 적용합니다.

        // 4. jQuery AJAX 요청 시작
        $.ajax({
            // 4-1. URL: 요청을 보낼 서버 컨트롤러의 엔드포인트 URL입니다.
            url: '/rpsPlay', 
            
            // 4-2. Type: HTTP 요청 메서드를 지정합니다 (POST를 사용하여 데이터 전송 및 상태 변경).
            type: 'POST',
            
            // 4-3. Data: 서버로 전송할 데이터를 객체 형태로 지정합니다. 
            // 이 데이터는 서버 컨트롤러의 @RequestParam으로 매핑됩니다.
            data: {
                playerChoiceStr: playerChoice, // 사용자의 선택 (예: 'ROCK')
                bet: betAmount                // 베팅 금액 (숫자)
            },
            
            // 4-4. DataType: 서버가 응답으로 보낼 데이터의 형식을 지정합니다 (JSON을 예상함).
            dataType: 'json',
            success: function(result) {
            	// 📢 서버에서 받은 JSON 객체를 콘솔에 출력하여 resultCode 값을 확인합니다.
                console.log("서버 응답 결과:", result); 
                
                // ❗ 컴퓨터의 선택 결과(result.data)가 콘솔에 나오는지 다시 확인합니다.
                console.log("컴퓨터 선택 (result.data):", result.rsData);
                // 서버 응답 성공 시 처리
                if (result.rsCode === 'S-1') {
				    // 1. 승패 메시지를 rsMsg에서 가져옵니다.
				    const winType = result.rsMsg;           
				    // 2. 컴퓨터 선택과 새 포인트를 rsData 객체에서 가져옵니다.
				    const computerChoice = result.rsData.computerChoice;
				    const newPoints = result.rsData.newPoints;
				 	
				    // 3. updateGameDisplay 함수에 winType을 첫 번째 인수로 전달합니다.
				    updateGameDisplay(winType, computerChoice, newPoints);
                } else {	
                    // F-1 또는 F-2 오류 처리 (예: 서버측 유효성 검사 실패)
                    alert(`게임 실패: \${result.rsMsg}`);
                    resultMessage.text(`게임 실패: \${result.rsMsg}`).removeClass().addClass('text-xl font-bold mb-2 text-center text-primary-content bg-error rounded-box p-2 shadow-lg w-full');
                }
            },
            error: function(jqXHR, textStatus, errorThrown) {
                // 통신 오류 발생 시 처리
                console.error('AJAX 요청 실패:', textStatus, errorThrown);
                alert('서버와 통신 중 오류가 발생했습니다.');
                resultMessage.text('통신 오류 발생').removeClass().addClass('text-xl font-bold mb-2 text-center text-primary-content bg-error rounded-box p-2 shadow-lg w-full');
            },
            complete: function() {
                // 요청 완료 후 버튼 재활성화
                playButtons.prop('disabled', false);
            }
        });
    }

    // --- 화면 업데이트 함수 ---
    function updateGameDisplay(winType, computerChoice, newPoints) {
        let emoji = '';
        
        // 컴퓨터 선택에 따른 이모지 설정
        switch (computerChoice) {
            case 'ROCK': emoji = '🪨'; break;
            case 'SCISSORS': emoji = '✂️'; break;
            case 'PAPER': emoji = '📄'; break;
            default: emoji = '❓';
        }
        computerChoiceDisplay.text(emoji);

        // 승패 메시지 및 스타일 설정
        resultMessage.text(`\${winType} 하셨습니다!`);
        resultMessage.removeClass('bg-primary bg-error bg-warning bg-success');
        
        if (winType === '승리') {
            resultMessage.addClass('bg-success');
        } else if (winType === '패배') {
            resultMessage.addClass('bg-error');
        } else {
            resultMessage.addClass('bg-warning'); // 무승부
        }
        
        // 포인트 업데이트
        if (newPoints !== undefined) {
            playerScoreDisplay.text(newPoints);
            currentPointDisplay.text(newPoints);
            bettingInput.attr('max', newPoints); // 베팅 한도 업데이트
        }
    }

    // --- 이벤트 리스너 등록 ---
    playButtons.on('click', function() {
        const playerChoice = $(this).data('choice'); // data-choice 속성 값 사용
        sendPlayRequest(playerChoice);
    });
    
    // 초기 메시지 스타일
    resultMessage.addClass('bg-primary');
});
</script>
</head>
<body>
<div class="flex flex-col items-center justify-between bg-base-200">
    
    <header class="w-full max-w-md p-2 pt-4"> 
    	<div class="stats shadow bg-primary text-primary-content w-full">

            <div class="stat place-items-center p-3"> 
	            <div class="stat-title text-base">
	            	<span class="rank-${loginedUserRankInfo.name}">${loginedUser.nickname}</span> 님의 포인트
	            </div> 
	            <div id="player-score" class="stat-value text-3xl">${point}</div>
                <div class="stat-desc">승리 횟수</div>
            </div>
            
            <div class="stat place-items-center p-3"> 
            	<div class="stat-title text-base">컴퓨터 점수</div>
                <div id="computer-score" class="stat-value text-3xl">0</div>
                <div class="stat-desc">패배 횟수</div>
            </div>
          
        </div>
    </header>
    
    <main class="flex flex-col items-center justify-center flex-grow w-full max-w-md px-6 py-2">
        
        <div class="form-control w-full mb-4 bg-neutral text-neutral-content p-4 rounded-box shadow-xl"> 
        <label class="label">
                <span class="label-text text-base font-bold text-neutral-content">이번 게임에 걸 포인트</span>
                <span class="label-text-alt text-neutral-content">현재 포인트: <span id="current-point">${point}</span></span>
            </label>
            <input 
            	name="bet"
                id="betting-point" 
                type="number" 
                placeholder="베팅할 포인트를 입력하세요" 
                value="100"
                min="10"
                max="${point}"
                step="10"
                class="input input-bordered w-full text-base text-base-content bg-base-100 text-center" />
            <label class="label">
                <span class="label-text-alt text-neutral-content">최소 베팅은 10 포인트입니다.</span>
            </label>
        </div>
        
        <h2 id="result-message" class="text-xl font-bold mb-2 text-center text-primary-content bg-primary rounded-box p-2 shadow-lg w-full"> 선택 후 게임을 시작하세요!
        </h2>
        
        <div class="card w-full bg-secondary shadow-xl mt-4"> <div class="card-body items-center text-center justify-center py-6"> <p class="text-sm text-secondary-content">컴퓨터의 선택</p>
                <div id="computer-choice" class="text-6xl font-extrabold text-white">❓</div> </div>
        </div>
        
    </main>
    <footer class="w-full max-w-lg p-4"> <div class="grid grid-cols-3 gap-3"> 
				<button id="rock-btn" class="btn btn-md btn-secondary" data-choice="ROCK"><span class="text-2xl">🪨</span> 바위</button>
                <button id="paper-btn" class="btn btn-md btn-accent" data-choice="PAPER"><span class="text-2xl">📄</span> 보</button>
                <button id="scissors-btn" class="btn btn-md btn-info" data-choice="SCISSORS"><span class="text-2xl">✂️</span> 가위</button>
        </div>
    </footer>
    
</div>
<%@ include file="../common/footer.jsp" %>
