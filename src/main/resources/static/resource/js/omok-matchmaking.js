document.addEventListener('DOMContentLoaded', () => {
    if (!window.OmokGame) {
        console.error("OmokGame object not found. omok-game.js might not be loaded or initialized correctly.");
        return;
    }

    const autoMatchBtn = document.getElementById('auto-match-btn');
    const cancelMatchBtn = document.getElementById('cancel-match-btn');
    const matchmakingStatus = document.getElementById('matchmaking-status');
    const createRoomBtn = document.getElementById('create-room-btn');
    const joinRoomBtn = document.getElementById('join-room-btn');
    const bettingPointInput = document.getElementById('betting-point');
    const roomIdInput = document.getElementById('room-id-input');

    // --- 매칭 UI 상태 관리 ---
    function setMatchmakingUI(isSearching) {
        if (isSearching) {
            matchmakingStatus.textContent = '상대방을 찾는 중...';
            autoMatchBtn.style.display = 'none';
            cancelMatchBtn.style.display = 'inline-block';
            createRoomBtn.disabled = true;
            joinRoomBtn.disabled = true;
            bettingPointInput.disabled = true;
            roomIdInput.disabled = true;
        } else {
            matchmakingStatus.textContent = '';
            autoMatchBtn.style.display = 'inline-block';
            cancelMatchBtn.style.display = 'none';
            createRoomBtn.disabled = false;
            joinRoomBtn.disabled = false;
            bettingPointInput.disabled = false;
            roomIdInput.disabled = false;
        }
    }

    // --- 이벤트 리스너 ---
    autoMatchBtn.addEventListener('click', () => {
        const bet = parseInt(bettingPointInput.value, 10);
        OmokGame.sendMessage('join_matchmaking', { userId: OmokGame.loginedUser.id, bet });
        setMatchmakingUI(true);
    });

    cancelMatchBtn.addEventListener('click', () => {
        OmokGame.sendMessage('cancel_matchmaking', { userId: OmokGame.loginedUser.id });
    });

    // --- 메시지 핸들러 등록 ---
    OmokGame.registerMessageHandler('searching', (payload) => {
        setMatchmakingUI(true);
        if(payload.message) {
            matchmakingStatus.textContent = payload.message;
        }
    });

    OmokGame.registerMessageHandler('match_found_confirm', (payload) => {
        const accept = confirm(`${payload.opponentNickname} (ELO: ${payload.opponentElo})님과 ${payload.betAmount}포인트로 대결하시겠습니까?`);
        if (accept) {
            OmokGame.sendMessage('accept_match', { userId: OmokGame.loginedUser.id, roomId: payload.roomId });
        } else {
            OmokGame.sendMessage('decline_match', { userId: OmokGame.loginedUser.id, roomId: payload.roomId });
        }
    });

    OmokGame.registerMessageHandler('match_declined', (payload) => {
        alert('상대방이 매치를 거절했습니다. 계속해서 상대를 찾습니다.');
        setMatchmakingUI(true);
    });

    OmokGame.registerMessageHandler('match_cancelled', (payload) => {
        setMatchmakingUI(false);
        alert('매칭이 취소되었습니다.');
    });

    // 에러 발생 시 UI 원상 복구 (매칭 관련 에러만 해당)
    OmokGame.registerMessageHandler('error', (payload) => {
        // 비공개방 관련 에러가 아니라면 매칭 UI 초기화
        if (!payload.message.includes("방을") && !payload.message.includes("참여") && !payload.message.includes("자신이 만든 방")) {
             setMatchmakingUI(false);
        }
    });
});