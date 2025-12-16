document.addEventListener('DOMContentLoaded', () => {
    if (!window.VegasGame) {
        console.error("VegasGame object not found. vegas-game.js might not be loaded or initialized correctly.");
        return;
    }

    const autoMatchBtn = document.getElementById('auto-match-btn');
    const cancelMatchBtn = document.getElementById('cancel-match-btn');
    const matchmakingStatus = document.getElementById('matchmaking-status');
    const createVegasRoomBtn = document.getElementById('create-vegas-room-btn');
    const joinVegasRoomBtn = document.getElementById('join-vegas-room-btn');
    const bettingPointInput = document.getElementById('betting-point');
    const playerCountSelect = document.getElementById('player-count');
    const roomIdInput = document.getElementById('game-id-input');

    function setMatchmakingUI(isSearching) {
        if (isSearching) {
            matchmakingStatus.textContent = '상대방을 찾는 중...';
            autoMatchBtn.style.display = 'none';
            cancelMatchBtn.style.display = 'inline-block';
            createVegasRoomBtn.disabled = true;
            joinVegasRoomBtn.disabled = true;
            bettingPointInput.disabled = true;
            playerCountSelect.disabled = true;
            roomIdInput.disabled = true;
        } else {
            matchmakingStatus.textContent = '';
            autoMatchBtn.style.display = 'inline-block';
            cancelMatchBtn.style.display = 'none';
            createVegasRoomBtn.disabled = false;
            joinVegasRoomBtn.disabled = false;
            bettingPointInput.disabled = false;
            playerCountSelect.disabled = false;
            roomIdInput.disabled = false;
        }
    }

    // --- 이벤트 리스너 ---
    autoMatchBtn.addEventListener('click', () => {
        const bet = parseInt(bettingPointInput.value, 10);
        const playerCount = parseInt(playerCountSelect.value, 10);
        if (isNaN(bet) || bet <= 0) {
            alert("베팅 금액을 올바르게 입력해주세요.");
            return;
        }
        VegasGame.sendMessage('join_vegas_matchmaking', { 
            userId: VegasGame.loginedUser.id, 
            bet: bet,
            playerCount: playerCount 
        });
        setMatchmakingUI(true);
    });

    cancelMatchBtn.addEventListener('click', () => {
        VegasGame.sendMessage('cancel_vegas_matchmaking', { userId: VegasGame.loginedUser.id });
    });

    // --- 메시지 핸들러 등록 ---
    VegasGame.registerMessageHandler('vegas_searching', (payload) => {
        setMatchmakingUI(true);
        matchmakingStatus.textContent = payload.message || '상대방을 찾는 중...';
    });

    VegasGame.registerMessageHandler('vegas_match_cancelled', (payload) => {
        setMatchmakingUI(false);
        alert('매칭이 취소되었습니다.');
    });

    // 에러 발생 시 UI 원상 복구 (매칭 관련 에러만 해당)
    VegasGame.registerMessageHandler('error', (payload) => {
        // "매칭" 이라는 단어가 포함된 에러 메시지일 경우
        if (payload.message.includes("매칭")) {
             setMatchmakingUI(false);
        }
    });
});
