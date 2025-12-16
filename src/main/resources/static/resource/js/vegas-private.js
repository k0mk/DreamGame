// src/main/resources/static/resource/js/vegas-private.js
// Remove document.addEventListener('DOMContentLoaded', ...)
window.VegasGame.privateInit = () => {
    if (!window.VegasGame) {
        console.error("VegasGame object not found. vegas-game.js must be loaded first.");
        return;
    }

    // Access elements directly via VegasGame object properties
    const gameIdInput = VegasGame.gameIdInput;
    const createVegasRoomBtn = VegasGame.createVegasRoomBtn;
    const joinVegasRoomBtn = VegasGame.joinVegasRoomBtn;
    const vegasRoomIdDisplay = VegasGame.vegasRoomIdDisplay;
    const startVegasGameBtn = VegasGame.startVegasGameBtn;
    const playersInLobby = VegasGame.playersInLobby;

    // --- 이벤트 리스너 ---
    createVegasRoomBtn.addEventListener('click', () => {
        const bet = parseInt(document.getElementById('betting-point').value, 10);
        if (isNaN(bet) || bet <= 0) {
            alert('유효한 베팅 금액을 입력해주세요.');
            return;
        }
        VegasGame.sendMessage('create_vegas_room', { userId: VegasGame.loginedUser.id, bet: bet });
        createVegasRoomBtn.disabled = true;
        joinVegasRoomBtn.disabled = true;
        gameIdInput.disabled = true;
    });

    joinVegasRoomBtn.addEventListener('click', () => {
        const gameId = gameIdInput.value.trim();
        if (!gameId) {
            alert('게임 ID를 입력해주세요.');
            return;
        }
        VegasGame.sendMessage('join_vegas_room', { gameId: gameId, userId: VegasGame.loginedUser.id });
        createVegasRoomBtn.disabled = true;
        joinVegasRoomBtn.disabled = true;
        gameIdInput.disabled = true;
    });

    startVegasGameBtn.addEventListener('click', () => {
        if (VegasGame.gameState.gameId) {
            VegasGame.sendMessage('start_vegas_game', { gameId: VegasGame.gameState.gameId, userId: VegasGame.loginedUser.id });
            startVegasGameBtn.disabled = true;
        } else {
            alert('유효한 게임방이 없습니다.');
        }
    });

    // --- 메시지 핸들러 등록 ---
    VegasGame.registerMessageHandler('vegas_room_created', (payload) => {
        VegasGame.gameState.gameId = payload.gameId;
        vegasRoomIdDisplay.innerHTML = `게임 ID: <strong>${payload.gameId}</strong>`;
        gameIdInput.value = payload.gameId;

        if (VegasGame.gameState.players && VegasGame.gameState.players[0].userId == VegasGame.loginedUser.numericId) {
            startVegasGameBtn.style.display = 'inline-block';
        }
    });

    VegasGame.registerMessageHandler('vegas_lobby_update', (payload) => {
        VegasGame.gameState = { ...VegasGame.gameState, ...payload };
        playersInLobby.innerHTML = '';
        VegasGame.gameState.players.forEach(p => {
            const li = document.createElement('li');
            li.textContent = p.nickname + (p.userId == VegasGame.loginedUser.numericId ? ' (나)' : '');
            playersInLobby.appendChild(li);
        });

        if (VegasGame.gameState.players.length >= 2 && VegasGame.gameState.players[0].userId == VegasGame.loginedUser.numericId) {
            startVegasGameBtn.style.display = 'inline-block';
        } else {
            startVegasGameBtn.style.display = 'none';
        }
    });

    VegasGame.registerMessageHandler('error', (payload) => {
        if (payload.message.includes("게임방") || payload.message.includes("참여") || payload.message.includes("방장")) {
            alert(`에러: ${payload.message}`);
            createVegasRoomBtn.disabled = false;
            joinVegasRoomBtn.disabled = false;
            gameIdInput.disabled = false;
            startVegasGameBtn.style.display = 'none';
        }
    });
}; // End of privateInit function

// No DOMContentLoaded listener here. This function will be called by VegasGame.init().