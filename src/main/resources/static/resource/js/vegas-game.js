window.VegasGame = {
    // --- DOM 요소 ---
    setupScreen: null,
    gameAndChat: null,
    currentPointsDisplay: null,
    gameIdInput: null,
    createVegasRoomBtn: null,
    joinVegasRoomBtn: null,
    vegasRoomIdDisplay: null,
    playersInLobby: null,
    startVegasGameBtn: null,
    
    // Game Screen Elements
    currentRoundSpan: null,
    playersInfoDiv: null,
    gameBoardDiv: null,
    turnStatusMessage: null, // New
    diceRollArea: null, // This seems unused, keep for now
    rollDiceBtn: null,
    rolledDiceDisplay: null, // Changed from currentDiceDisplay
    diceSelectionArea: null, // New
    diceSelectionButtons: [], // New
    rollStatusP: null,

    // Chat Elements
    chatContainer: null,
    chatMessages: null,
    chatInput: null,
    sendChatBtn: null,

    // --- 게임 상태 변수 ---
    loginedUser: { id: null, nickname: null },
    ws: null,
    gameName: null,
    gameState: {}, // 서버로부터 받은 게임 상태 전체
    chosenDiceValueForPlacement: null, // New: 사용자가 선택한 주사위 값
    messageHandlers: {}, // 액션별 핸들러 저장소

    init() {
        alert("VegasGame.init() is running from latest code!"); // Temporary alert for debugging deployment
        // DOM 요소 초기화
        this.setupScreen = document.getElementById('setup-screen');
        this.gameAndChat = document.getElementById('game-and-chat');
        this.currentPointsDisplay = document.getElementById('current-points-display');

        this.gameIdInput = document.getElementById('game-id-input');
        this.createVegasRoomBtn = document.getElementById('create-vegas-room-btn');
        this.joinVegasRoomBtn = document.getElementById('join-vegas-room-btn');
        this.vegasRoomIdDisplay = document.getElementById('vegas-room-id-display');
        this.playersInLobby = document.getElementById('players-in-lobby');
        this.startVegasGameBtn = document.getElementById('start-vegas-game-btn');
        this.autoMatchBtn = document.getElementById('auto-match-btn');
        this.cancelMatchBtn = document.getElementById('cancel-match-btn');
        this.matchmakingStatus = document.getElementById('matchmaking-status');


        this.currentRoundSpan = document.getElementById('current-round');
        this.playersInfoDiv = document.getElementById('players-info-container');
        console.log("playersInfoDiv on init:", this.playersInfoDiv);
        this.gameBoardDiv = document.getElementById('game-board');
        this.turnStatusMessage = document.getElementById('turn-status-message'); // Initialize new element
        console.log("turnStatusMessage on init:", this.turnStatusMessage);
        this.diceRollArea = document.getElementById('my-dice-area'); // Corrected from 'dice-roll-area' to 'my-dice-area'
        console.log("diceRollArea (my-dice-area) on init:", this.diceRollArea);
        this.rollDiceBtn = document.getElementById('roll-dice-btn');
        this.rolledDiceDisplay = document.getElementById('rolled-dice-display'); // Changed
        this.diceSelectionArea = document.getElementById('dice-selection-area'); // New
        this.diceSelectionButtons = Array.from(this.diceSelectionArea.querySelectorAll('.dice-selection-btn')); // New


        this.diceSelectionButtons.forEach(button => {
            button.addEventListener('click', (event) => {
                const diceValue = parseInt(event.target.dataset.diceValue, 10);
                this.handleDiceSelection(diceValue);
            });
        });
        
        this.rollStatusP = document.getElementById('roll-status');

        this.chatContainer = document.getElementById('chat-container');
        this.chatMessages = document.getElementById('chat-messages');
        this.chatInput = document.getElementById('chat-input');
        this.sendChatBtn = document.getElementById('send-chat-btn');
        
        // 사용자 정보 및 게임 이름
        this.loginedUser.id = document.getElementById('loginedUserId').value;
        this.loginedUser.numericId = parseInt(document.getElementById('loginedUserNumericId').value, 10);
        this.loginedUser.nickname = document.getElementById('loginedUserNickname').value;
        this.gameName = document.getElementById('gameName').value;

        this.initWebSocket();
        this.initEventListeners();
        this.registerCoreMessageHandlers();

        if (window.VegasGame.privateInit) {
            window.VegasGame.privateInit();
        }
        if (window.VegasGame.matchmakingInit) {
            window.VegasGame.matchmakingInit();
        }
        
        if (typeof setupBettingLimit === 'function') {
            setupBettingLimit();
        }
    },

    initWebSocket() {
        if (!this.loginedUser.numericId) {
            alert("로그인이 필요합니다.");
            window.location.href = "/member/login";
            return;
        }
        if (!this.gameName) {
            alert("게임 타입을 찾을 수 없습니다.");
            return;
        }
        const protocol = window.location.protocol === 'https:' ? 'wss:' : 'ws:';
        const host = window.location.host;
        this.ws = new WebSocket(`${protocol}//${host}/ws/game/${this.gameName}`);

        this.ws.onopen = () => console.log(`WebSocket connection established for ${this.gameName}`);
        this.ws.onclose = () => console.log('WebSocket connection closed');
        this.ws.onerror = (error) => console.error('WebSocket Error: ', error);
        this.ws.onmessage = (event) => {
            const message = JSON.parse(event.data);
            this.handleServerMessage(message);
        };
    },
    
    registerMessageHandler(action, handler) {
        if (!this.messageHandlers[action]) {
            this.messageHandlers[action] = [];
        }
        this.messageHandlers[action].push(handler.bind(this));
    },
    
    handleServerMessage(message) {
        console.log('Message from server:', message);
        const { action, payload } = message;

        const handlers = this.messageHandlers[action];
        if (handlers && handlers.length > 0) {
            handlers.forEach(handler => handler(payload));
        } else {
            console.warn(`No handler registered for action: ${action}`);
        }
    },
    
    // 핵심 게임 메시지 핸들러 등록 (로비 및 게임 진행 공통)
    registerCoreMessageHandlers() {
        this.registerMessageHandler('vegas_lobby_update', (payload) => {
            this.gameState = { ...this.gameState, ...payload };
            this.updateLobbyPlayers(payload.players);
        });

        this.registerMessageHandler('vegas_room_created', (payload) => {
            this.gameState.gameId = payload.gameId;
            this.vegasRoomIdDisplay.innerHTML = `게임 ID: <strong>${payload.gameId}</strong>`;
            this.gameIdInput.value = payload.gameId;
            // 방장에게 게임 시작 버튼 표시 (첫 번째 플레이어가 방장)
            this.startVegasGameBtn.style.display = 'inline-block';
        });

        this.registerMessageHandler('vegas_game_started', (payload) => {
            console.log("Game started, updating UI.");
            this.setupScreen.style.display = 'none';
            this.gameAndChat.style.display = 'flex';
            this.gameState = { ...this.gameState, ...payload };
            this.updateGameUI();
            this.addChatMessage('시스템', `[알림] 게임이 시작되었습니다! 라운드 ${payload.round}`, 'system');
        });

        this.registerMessageHandler('dice_rolled', (payload) => {
            this.gameState = { ...this.gameState, ...payload };
            this.updateGameUI(); // 굴린 주사위와 턴 정보 업데이트
            this.addChatMessage('시스템', `${payload.currentPlayerNickname}님이 주사위를 굴렸습니다.`, 'system');
        });

        this.registerMessageHandler('dice_placed', (payload) => {
            this.gameState = { ...this.gameState, ...payload };
            this.updateGameUI(); // 놓인 주사위와 턴 정보 업데이트
            this.addChatMessage('시스템', `${payload.currentPlayerNickname}님이 주사위를 배치했습니다.`, 'system');
        });

        this.registerMessageHandler('next_turn', (payload) => {
            this.gameState = { ...this.gameState, ...payload };
            this.updateGameUI();
            this.addChatMessage('시스템', `[알림] ${payload.currentPlayerNickname}님의 턴입니다.`, 'system');
        });

        this.registerMessageHandler('round_ended', (payload) => {
            this.gameState = { ...this.gameState, ...payload };
            this.updateGameUI();
            this.addChatMessage('시스템', `[알림] 라운드 ${payload.round} 종료! 점수 정산!`, 'system');
        });

        this.registerMessageHandler('new_round_started', (payload) => {
            console.log("New round started, updating UI.");
            this.gameState = { ...this.gameState, ...payload };
            this.updateGameUI();
            this.addChatMessage('시스템', `[알림] 라운드 ${payload.round} 시작!`, 'system');
        });

        this.registerMessageHandler('vegas_game_over', (payload) => {
            this.gameState = { ...this.gameState, ...payload };
            this.updateGameUI();
            this.addChatMessage('시스템', `[알림] 게임 종료! 최종 결과:`, 'system');
            payload.players.sort((a, b) => b.score - a.score).forEach((p, index) => {
                this.addChatMessage('시스템', `${index + 1}위: ${p.nickname} (${p.score}점)`, 'system');
            });
            alert('게임이 종료되었습니다!');
            setTimeout(() => window.location.href = "/games/vegas", 5000); // 5초 후 로비로 돌아감
        });
        
        this.registerMessageHandler('vegas_game_aborted', (payload) => {
            alert(`게임 취소됨: ${payload.message}`);
            setTimeout(() => window.location.href = "/games/vegas", 3000);
        });

        this.registerMessageHandler('new_message', (payload) => {
            this.addChatMessage(payload.sender, payload.message, payload.className, payload.rankInfo);
        });
        
        this.registerMessageHandler('request_dice_roll', (payload) => {
            console.log("Handling request_dice_roll. Is it my turn?", this.gameState.playerTurnUserId == this.loginedUser.numericId);
            // 현재 플레이어에게 주사위 굴림 버튼 활성화
            if (this.gameState.playerTurnUserId == this.loginedUser.numericId) {
                this.rollDiceBtn.style.display = 'inline-block';
                this.rollDiceBtn.disabled = false;
                this.rollStatusP.textContent = '주사위를 굴려주세요!';
            } else {
                this.rollDiceBtn.style.display = 'none';
                this.rollDiceBtn.disabled = true;
                this.rollStatusP.textContent = `${this.gameState.currentPlayerNickname}님 턴입니다.`;
            }
        });

        this.registerMessageHandler('error', (payload) => {
            alert(`에러: ${payload.message}`);
        });
    },

    // 로비 플레이어 목록 업데이트
    updateLobbyPlayers(players) {
        this.playersInLobby.innerHTML = '';
        players.forEach(p => {
            const li = document.createElement('li');
            li.textContent = p.nickname;
            this.playersInLobby.appendChild(li);
        });
        // 게임 시작 버튼 활성화/비활성화
        if (players.length >= 2 && players[0].userId == this.loginedUser.numericId) { // 방장이 2명 이상일 때
            this.startVegasGameBtn.style.display = 'inline-block';
        } else {
            this.startVegasGameBtn.style.display = 'none';
        }
    },

    // 게임 UI 전체 업데이트
    updateGameUI() {
        console.log("updateGameUI called. playerTurnUserId:", this.gameState.playerTurnUserId, "loginedUser.numericId:", this.loginedUser.numericId);
        this.currentRoundSpan.textContent = this.gameState.round;
        this.updatePlayersInfo();
        this.updateCasinos();
        this.updateDiceRollArea(); // This function handles dice-related button states.

        // Toggle visibility of my-dice-area and turn-status-message
        if (this.diceRollArea && this.turnStatusMessage) { // diceRollArea is a ref to my-dice-area
            if (this.gameState.playerTurnUserId == this.loginedUser.numericId) {
                console.log("It's my turn. Showing my-dice-area.");
                this.diceRollArea.classList.remove('hidden-element'); // Show my-dice-area
                this.turnStatusMessage.classList.add('hidden-element'); // Hide turn message
            } else {
                console.log("It's not my turn. Hiding my-dice-area, showing turn-status-message.");
                this.diceRollArea.classList.add('hidden-element'); // Hide my-dice-area
                this.turnStatusMessage.classList.remove('hidden-element'); // Show turn message
                const currentPlayer = this.gameState.players.find(p => p.userId == this.gameState.playerTurnUserId);
                if (currentPlayer) {
                     this.turnStatusMessage.querySelector('h4').textContent = `${currentPlayer.nickname}님의 차례입니다.`;
                } else {
                     this.turnStatusMessage.querySelector('h4').textContent = `다른 플레이어의 차례입니다.`;
                }
            }
        }
    },

    updatePlayersInfo() {
        if (!this.playersInfoDiv) {
            console.error("playersInfoDiv is null! Cannot update players info.");
            return;
        }
        this.playersInfoDiv.innerHTML = '';
        this.gameState.players.forEach(player => {
            const playerDiv = document.createElement('div');
            playerDiv.classList.add('player-info');
            if (player.userId == this.gameState.playerTurnUserId) {
                playerDiv.classList.add('player-turn');
            }
            
            let nicknameHtml = `<strong>${player.nickname}</strong>`;
            if (player.rankInfo && player.rankInfo.name) {
                nicknameHtml = `<strong class="rank-${player.rankInfo.name}">${player.nickname}</strong>`;
            }
            
            let rolledDiceInfo = '';
            // 현재 플레이어의 굴린 주사위는 항상 표시
            if (player.userId == this.loginedUser.numericId) {
                if (player.rolledDiceThisTurn && player.rolledDiceThisTurn.length > 0) {
                    rolledDiceInfo = `(굴린 주사위: ${player.rolledDiceThisTurn.join(', ')})`;
                }
            } else {
                // 상대방의 굴린 주사위는 "상대방 주사위"로 표시
                if (player.rolledDiceThisTurn && player.rolledDiceThisTurn.length > 0) {
                    rolledDiceInfo = `(상대방 주사위)`;
                }
            }

            playerDiv.innerHTML = `
                ${nicknameHtml}
                (점수: <span class="player-score">${player.score}</span>)
                (주사위: ${player.diceInHandCount})
                ${rolledDiceInfo}
            `;
            this.playersInfoDiv.appendChild(playerDiv);
        });
    },

    updateCasinos() {
        this.gameBoardDiv.innerHTML = '';
        const activeCasinos = this.gameState.activeCasinos || 6; // Fallback to 6
        for (let i = 1; i <= activeCasinos; i++) {
            const casinoDiv = document.createElement('div');
            casinoDiv.classList.add('casino');
            casinoDiv.dataset.casinoNumber = i; // 클릭 이벤트에 사용할 데이터 속성
            casinoDiv.innerHTML = `
                <h4>카지노 ${i}</h4>
                <div class="casino-money">돈: ${this.gameState.casinoMoney[i] ? this.gameState.casinoMoney[i].join(', ') : '없음'}</div>
                <div class="casino-dice">주사위: ${this.formatPlacedDice(this.gameState.placedDiceByCasino[i])}</div>
            `;
            // 현재 턴인 플레이어만 주사위 배치 가능하며, 주사위 값이 선택되어 있어야 함
            if (this.gameState.playerTurnUserId == this.loginedUser.numericId && this.chosenDiceValueForPlacement !== null) {
                casinoDiv.onclick = () => this.handleCasinoClick(i);
                casinoDiv.style.cursor = 'pointer';
                casinoDiv.classList.add('casino-clickable'); // Add visual cue
            } else {
                casinoDiv.style.cursor = 'default';
                casinoDiv.onclick = null;
                casinoDiv.classList.remove('casino-clickable'); // Remove visual cue
            }
            this.gameBoardDiv.appendChild(casinoDiv);
        }
    },

    formatPlacedDice(placedDiceList) {
        if (!placedDiceList || placedDiceList.length === 0) return '없음';
        return placedDiceList.map(pd => `${pd.diceValue}x${pd.count} (${this.getPlayerNickname(pd.userId)})`).join(', ');
    },

    getPlayerNickname(userId) {
        const player = this.gameState.players.find(p => p.userId == userId);
        return player ? player.nickname : '알 수 없음';
    },

    updateDiceRollArea() {
        // Reset selection buttons and clear their styles
        this.diceSelectionButtons.forEach(button => {
            button.disabled = true;
            button.classList.remove('btn-primary', 'btn-outline', 'btn-active'); // Remove any active/style classes
        });

        // Clear rolled dice display
        this.rolledDiceDisplay.innerHTML = '';
        this.chosenDiceValueForPlacement = null; // Reset chosen dice value when area is updated

        if (this.gameState.currentRolledDice && this.gameState.currentRolledDice.length > 0) {
            // Display the rolled dice
            this.gameState.currentRolledDice.forEach(diceValue => {
                const diceIcon = document.createElement('span');
                diceIcon.classList.add('dice-icon', `dice-${diceValue}`); // Assuming CSS classes for dice icons
                diceIcon.textContent = diceValue; // Fallback text, ideally use icon font or SVG
                this.rolledDiceDisplay.appendChild(diceIcon);
            });

            // Get unique rolled dice values
            const uniqueRolledDice = [...new Set(this.gameState.currentRolledDice.map(Number))];

            // Enable dice selection buttons for unique rolled values
            this.diceSelectionButtons.forEach(button => {
                const buttonDiceValue = parseInt(button.dataset.diceValue, 10);
                if (uniqueRolledDice.includes(buttonDiceValue)) {
                    button.disabled = false;
                    button.classList.add('btn-primary'); // Highlight available choices
                } else {
                    button.classList.add('btn-outline'); // Show as available but not selected
                }
            });

            this.rollStatusP.textContent = '굴린 주사위 중 배치할 값을 선택하세요.';
            this.rollDiceBtn.style.display = 'none'; // Hide roll button after rolling
            this.rollDiceBtn.disabled = true;

        } else if (this.gameState.playerTurnUserId == this.loginedUser.numericId) {
            this.rollDiceBtn.style.display = 'inline-block';
            this.rollDiceBtn.disabled = false; // Ensure it's enabled if it's player's turn and no dice rolled
            this.rollStatusP.textContent = '주사위를 굴려주세요!';
        } else {
            this.rollDiceBtn.style.display = 'none';
            this.rollDiceBtn.disabled = true;
            this.rollStatusP.textContent = `${this.gameState.currentPlayerNickname}님 턴입니다.`;
        }
    },

    // 카지노 클릭 시 주사위 배치 처리
    handleCasinoClick(casinoNumber) {
        console.log("handleCasinoClick called for casino:", casinoNumber);
        if (this.chosenDiceValueForPlacement === null) {
            console.warn("No dice value chosen for placement.");
            alert("먼저 배치할 주사위 값을 선택해주세요.");
            return;
        }
        console.log("Chosen dice value for placement:", this.chosenDiceValueForPlacement);

        const diceValue = this.chosenDiceValueForPlacement;
        // The check this.gameState.currentRolledDice.includes(diceValue) should ideally be done server-side
        // but keeping it here for immediate client-side feedback.
        if (!isNaN(diceValue) && this.gameState.currentRolledDice && this.gameState.currentRolledDice.includes(diceValue)) {
            this.sendMessage('place_dice', {
                gameId: this.gameState.gameId,
                userId: this.loginedUser.numericId,
                casinoNumber: casinoNumber,
                diceValue: diceValue
            });
            // Reset after sending message
            this.chosenDiceValueForPlacement = null;
            // Disable all casino clicks until next selection/roll
            this.gameBoardDiv.querySelectorAll('.casino').forEach(casinoDiv => {
                casinoDiv.style.cursor = 'default';
                casinoDiv.classList.remove('casino-clickable');
                casinoDiv.onclick = null; // Remove the click handler
            });
            // Also reset dice selection buttons state
            this.diceSelectionButtons.forEach(button => {
                button.classList.remove('btn-active', 'btn-primary');
                button.classList.add('btn-outline'); // Make them look inactive
                button.disabled = true;
            });
            this.rollStatusP.textContent = '주사위가 배치되었습니다. 다음 턴을 기다리세요.';


        } else {
            alert("선택된 주사위 값은 굴린 주사위에 없습니다. 다시 선택해주세요.");
            // Re-enable dice selection for the current rolled dice if the chosen value was invalid
            // This would require calling updateDiceRollArea() again or specific logic here
            // For now, relying on the server to send the next turn state which will reset UI.
        }
    },

    addChatMessage(sender, message, className = '', rankInfo = null) {
        const messageElement = document.createElement('div');
        messageElement.classList.add('message');
        if (className) {
            messageElement.classList.add(className);
        }
        
        const senderSpan = document.createElement('span');
        senderSpan.className = 'author';
        senderSpan.textContent = `${sender}: `;

	    if (rankInfo && rankInfo.name) {
	        senderSpan.classList.add(`rank-${rankInfo.name}`);
	    }
        
        const messageSpan = document.createElement('span');
        messageSpan.className = 'text';
        messageSpan.textContent = message;

        messageElement.appendChild(senderSpan);
        messageElement.appendChild(messageSpan);
        this.chatMessages.appendChild(messageElement);
        this.chatMessages.scrollTop = this.chatMessages.scrollHeight; // 항상 최신 메시지가 보이도록 스크롤
    },
    
    // 이벤트 리스너 초기화 (캔버스 및 채팅)
    initEventListeners() {
        // 주사위 굴리기 버튼
        this.rollDiceBtn.addEventListener('click', () => {
            this.sendMessage('roll_dice', { gameId: this.gameState.gameId, userId: this.loginedUser.numericId });
            this.rollDiceBtn.style.display = 'none'; // 주사위 굴린 후 버튼 비활성화
        });

        // 채팅 메시지 전송 이벤트 리스너
        this.sendChatBtn.addEventListener('click', () => {
            const message = this.chatInput.value.trim();
            if (message && this.gameState.gameId) {
                this.sendMessage('chat', { gameId: this.gameState.gameId, message: message });
                this.chatInput.value = '';
            }
        });
        
        this.chatInput.addEventListener('keypress', (e) => {
            if (e.key === 'Enter') {
                this.sendChatBtn.click();
            }
        });
    },

    // 메시지 전송 헬퍼
    sendMessage(action, payload) {
        if (this.ws && this.ws.readyState === WebSocket.OPEN) {
            const message = { action, payload };
            this.ws.send(JSON.stringify(message));
        } else {
            console.error('WebSocket is not connected.');
            this.resetToSetupScreenWithMessage('서버와의 연결이 끊겼습니다. 다시 시도해주세요.');
        }
    },

    handleDiceSelection(diceValue) {
        this.chosenDiceValueForPlacement = diceValue;

        // Visual feedback for the selected dice value
        this.diceSelectionButtons.forEach(button => {
            if (parseInt(button.dataset.diceValue, 10) === diceValue) {
                button.classList.add('btn-active'); // Highlight selected button
            } else {
                button.classList.remove('btn-active'); // Remove highlight from others
            }
            // Do NOT disable all selection buttons here. They will be disabled by updateDiceRollArea
            // when the next state comes from the server. This prevents premature disabling.
        });

        this.rollStatusP.textContent = `${diceValue} 주사위를 배치할 카지노를 선택하세요.`;

        // Make casinos clickable for placement
        this.gameBoardDiv.querySelectorAll('.casino').forEach(casinoDiv => {
             // Only if current player has selected a dice value, make casinos clickable
            if (this.gameState.playerTurnUserId == this.loginedUser.numericId) {
                casinoDiv.style.cursor = 'pointer';
                // Optionally add a class to highlight clickable casinos
                casinoDiv.classList.add('casino-clickable');
                // Re-attach the click handler here
                const casinoNumber = parseInt(casinoDiv.dataset.casinoNumber, 10);
                casinoDiv.onclick = () => this.handleCasinoClick(casinoNumber);
            }
        });
    },

    // 화면 초기화 헬퍼
    resetToSetupScreenWithMessage(message) {
        alert(message + "\n페이지를 새로고침합니다.");
        window.location.reload();
    }
};

document.addEventListener('DOMContentLoaded', () => VegasGame.init());
