document.addEventListener('DOMContentLoaded', () => {
    // OmokGame 객체가 이미 로드되어 있다고 가정
    if (!window.OmokGame) {
        console.error("OmokGame object not found. omok-game.js might not be loaded or initialized correctly.");
        return;
    }

    const createRoomBtn = document.getElementById('create-room-btn');
    const joinRoomBtn = document.getElementById('join-room-btn');
    const roomIdInput = document.getElementById('room-id-input');
    const roomIdDisplay = document.getElementById('room-id-display');
    
    // 자동 매칭 관련 버튼은 omok-matchmaking.js에서 관리하므로 여기서 참조만
    const autoMatchBtn = document.getElementById('auto-match-btn');
    const cancelMatchBtn = document.getElementById('cancel-match-btn');

    // --- 이벤트 리스너 ---
    createRoomBtn.addEventListener('click', () => {
        const bet = parseInt(OmokGame.bettingPointInput.value, 10);
        OmokGame.sendMessage('create_room', { userId: OmokGame.loginedUser.id, bet });
    });

    joinRoomBtn.addEventListener('click', () => {
        const roomId = roomIdInput.value.trim().toUpperCase();
        if (!roomId) {
            alert('참여 코드를 입력해주세요.');
            return;
        }
        OmokGame.sendMessage('join_room', { userId: OmokGame.loginedUser.id, roomId });
    });

    // --- 메시지 핸들러 등록 ---
    OmokGame.registerMessageHandler('room_created', (payload) => {
        OmokGame.gameState.roomId = payload.roomId;
        
        // UI 변경: 방 만들기/참여 영역 숨기기 및 참여 코드 표시
        OmokGame.bettingPointInput.disabled = true;
        createRoomBtn.style.display = 'none';
        autoMatchBtn.style.display = 'none';
        cancelMatchBtn.style.display = 'none'; // 자동 매칭 취소 버튼도 숨김
        joinRoomBtn.style.display = 'none';
        roomIdInput.style.display = 'none';

        const a = document.createElement('a');
        a.href = '#';
        a.textContent = payload.roomId;
        a.title = '클릭하여 복사';
        a.style.textDecoration = 'underline';
        a.onclick = (e) => {
            e.preventDefault();
            navigator.clipboard.writeText(payload.roomId).then(() => {
                roomIdDisplay.innerHTML = `참여 코드: <strong>${payload.roomId}</strong> (복사됨!)`;
            });
        };
        roomIdDisplay.innerHTML = `방 생성 완료! 참여 코드: `;
        roomIdDisplay.appendChild(a);
    });

    // 에러 발생 시 UI 원상 복구 (비공개방 관련 에러만 해당)
    OmokGame.registerMessageHandler('error', (payload) => {
        if (payload.message.includes("방을 생성할 수 없습니다") || payload.message.includes("참여할 수 없는 방입니다") || payload.message.includes("포인트가 부족하여") || payload.message.includes("자신이 만든 방")) {
            OmokGame.bettingPointInput.disabled = false;
            createRoomBtn.style.display = 'inline-block';
            autoMatchBtn.style.display = 'inline-block'; // 자동 매칭 버튼 다시 표시
            cancelMatchBtn.style.display = 'none'; // 취소 버튼 숨김
            joinRoomBtn.style.display = 'inline-block';
            roomIdInput.style.display = 'inline-block';
            roomIdDisplay.innerHTML = ""; // 메시지 초기화
        }
    });
});