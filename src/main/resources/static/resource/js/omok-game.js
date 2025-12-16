window.OmokGame = {
    // --- DOM 요소 ---
    setupScreen: null,
    gameScreen: null,
    gameAndChat: null,
    bettingPointInput: null,
    roomIdInput: null,
    roomIdDisplay: null,
    statusBox: null,
    canvas: null,
    ctx: null,
    chatContainer: null,
    chatMessages: null,
    chatInput: null,
    sendChatBtn: null,

    // --- 게임 상태 변수 ---
    loginedUser: { id: null, nickname: null },
    ws: null,
    gameState: {},
    BOARD_SIZE: 15,
    PADDING: 20,
    CELL_SIZE: 0,

    // --- 메시지 핸들러 저장소 ---
    messageHandlers: {},

    // 초기화 함수
    init() {
        // DOM 요소 초기화
        this.setupScreen = document.getElementById('setup-screen');
        this.gameScreen = document.getElementById('game-screen');
        this.gameAndChat = document.getElementById('game-and-chat');
        this.bettingPointInput = document.getElementById('betting-point');
        this.roomIdInput = document.getElementById('room-id-input');
        this.roomIdDisplay = document.getElementById('room-id-display');
        this.statusBox = document.getElementById('status-box');
        this.canvas = document.getElementById('omok-board');
        this.ctx = this.canvas.getContext('2d');
        this.chatContainer = document.getElementById('chat-container');
        this.chatMessages = document.getElementById('chat-messages');
        this.chatInput = document.getElementById('chat-input');
        this.sendChatBtn = document.getElementById('send-chat-btn');
        
        // 사용자 정보
        this.loginedUser.id = document.getElementById('loginedUserId').value;
        this.loginedUser.nickname = document.getElementById('loginedUserNickname').value;

        this.CELL_SIZE = (this.canvas.width - 2 * this.PADDING) / (this.BOARD_SIZE - 1);

        this.initWebSocket();
        this.drawBoard();
        this.initEventListeners();
        this.registerCoreMessageHandlers();
        
        if (typeof setupBettingLimit === 'function') {
            setupBettingLimit();
        }
    },

    // 웹소켓 초기화
    initWebSocket() {
        if (!this.loginedUser.id) {
            alert("로그인이 필요합니다.");
            window.location.href = "/member/login";
            return;
        }
        const gameName = document.getElementById('gameName').value;
        if (!gameName) {
            alert("게임 타입을 찾을 수 없습니다.");
            return;
        }
        const protocol = window.location.protocol === 'https:' ? 'wss:' : 'ws:';
        const host = window.location.host;
        this.ws = new WebSocket(`${protocol}//${host}/ws/game/${gameName}`);

        this.ws.onopen = () => console.log(`WebSocket connection established for ${gameName}`);
        this.ws.onclose = () => console.log('WebSocket connection closed');
        this.ws.onerror = (error) => console.error('WebSocket Error: ', error);
        this.ws.onmessage = (event) => {
            const message = JSON.parse(event.data);
            this.handleServerMessage(message);
        };
    },

    // 메시지 핸들러 등록
    registerMessageHandler(action, handler) {
        if (!this.messageHandlers[action]) {
            this.messageHandlers[action] = [];
        }
        this.messageHandlers[action].push(handler);
    },
    
    // 서버 메시지 처리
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
    
    // 핵심 게임 메시지 핸들러 등록
    registerCoreMessageHandlers() {
        this.registerMessageHandler('game_start', (payload) => {
            this.setupScreen.style.display = 'none';
            this.gameAndChat.style.display = 'flex';
            this.gameState = { ...this.gameState, ...payload };
            this.updateGameInfo();
            this.drawBoard();
            this.addChatMessage('시스템', `[알림] 게임이 시작되었습니다. ${this.gameState.playerNicknames[0]} vs ${this.gameState.playerNicknames[1]}`, 'system');
        });

        this.registerMessageHandler('update_state', (payload) => {
            this.gameState = { ...this.gameState, ...payload };
            this.updateGameInfo();
            this.drawBoard();
        });

        this.registerMessageHandler('game_over', (payload) => {
            this.gameState = { ...this.gameState, ...payload };
            this.drawBoard();
            let messageText;
            let messageClass;

            if (payload.winnerNickname) {
                if (payload.winnerNickname === this.loginedUser.nickname) {
                    messageText = '🎉 승리했습니다! 🎉';
                    messageClass = 'win';
                } else {
                    messageText = `😥 패배했습니다. 승자는 ${payload.winnerNickname}님 입니다.`;
                    messageClass = 'lose';
                }
            } else {
                messageText = '무승부입니다!';
                messageClass = 'system';
            }
            this.addChatMessage('시스템', messageText, messageClass);
            this.statusBox.textContent = `게임 종료! 승자: ${payload.winnerNickname}`; // 기존 상태 메시지도 업데이트
            
            setTimeout(() => window.location.reload(), 5000);
        });

        this.registerMessageHandler('game_aborted', (payload) => {
            this.addChatMessage('시스템', `게임 무효: ${payload.message}`, 'system');
            alert(`게임 무효: ${payload.message}`);
            setTimeout(() => window.location.reload(), 3000);
        });

        this.registerMessageHandler('new_message', (payload) => {
            this.addChatMessage(payload.sender, payload.message, payload.className);
        });
        
        this.registerMessageHandler('error', (payload) => {
            alert(`에러: ${payload.message}`);
        });
    },

    // 채팅 메시지 추가 헬퍼
    addChatMessage(sender, message, className = '') {
        const messageElement = document.createElement('div');
        messageElement.classList.add('message');
        if (className) {
            messageElement.classList.add(className);
        }
        
        const senderSpan = document.createElement('span');
        senderSpan.className = 'author';
        senderSpan.textContent = `${sender}: `;
        
        const messageSpan = document.createElement('span');
        messageSpan.className = 'text';
        messageSpan.textContent = message;

        messageElement.appendChild(senderSpan);
        messageElement.appendChild(messageSpan);
        this.chatMessages.appendChild(messageElement);
        this.chatMessages.scrollTop = this.chatMessages.scrollHeight; // 항상 최신 메시지가 보이도록 스크롤
    },
    
    // UI 업데이트
    updateGameInfo() {
        if (!this.gameState.playerNicknames || !this.gameState.playerEmails) return;

        const player1NicknameSpan = document.getElementById('player1-id');
        const player2NicknameSpan = document.getElementById('player2-id');

        player1NicknameSpan.textContent = this.gameState.playerNicknames[0];
        player2NicknameSpan.textContent = this.gameState.playerNicknames[1];
        document.getElementById('game-bet-amount').textContent = this.gameState.betAmount;

        const player1RankInfo = this.gameState.playerRanks ? this.gameState.playerRanks[0] : null;
        const player2RankInfo = this.gameState.playerRanks ? this.gameState.playerRanks[1] : null;

        player1NicknameSpan.className = ''; 
        player2NicknameSpan.className = '';
        if(player1RankInfo) player1NicknameSpan.classList.add(`rank-${player1RankInfo.name}`);
        if(player2RankInfo) player2NicknameSpan.classList.add(`rank-${player2RankInfo.name}`);

        const p1Info = document.getElementById('player1-info');
        const p2Info = document.getElementById('player2-info');
        p1Info.classList.remove('current-turn');
        p2Info.classList.remove('current-turn');

        if (this.gameState.currentPlayerId === this.gameState.playerEmails[0]) {
            p1Info.classList.add('current-turn');
            this.statusBox.textContent = this.gameState.playerEmails[0] === this.loginedUser.id ? "당신의 차례입니다." : "상대방의 차례입니다.";
        } else if (this.gameState.currentPlayerId === this.gameState.playerEmails[1]) {
            p2Info.classList.add('current-turn');
            this.statusBox.textContent = this.gameState.playerEmails[1] === this.loginedUser.id ? "당신의 차례입니다." : "상대방의 차례입니다.";
        }
    },

    // 그리기 함수
    drawBoard() {
        this.ctx.clearRect(0, 0, this.canvas.width, this.canvas.height);
        this.ctx.fillStyle = '#D2B48C';
        this.ctx.fillRect(0, 0, this.canvas.width, this.canvas.height);

        this.ctx.strokeStyle = '#000';
        this.ctx.lineWidth = 1;
        for (let i = 0; i < this.BOARD_SIZE; i++) {
            this.ctx.beginPath();
            this.ctx.moveTo(this.PADDING + i * this.CELL_SIZE, this.PADDING);
            this.ctx.lineTo(this.PADDING + i * this.CELL_SIZE, this.canvas.height - this.PADDING);
            this.ctx.stroke();

            this.ctx.beginPath();
            this.ctx.moveTo(this.PADDING, this.PADDING + i * this.CELL_SIZE);
            this.ctx.lineTo(this.canvas.width - this.PADDING, this.PADDING + i * this.CELL_SIZE);
            this.ctx.stroke();
        }
 
        if (this.gameState.board) { 
            for (let y = 0; y < this.BOARD_SIZE; y++) {
                for (let x = 0; x < this.BOARD_SIZE; x++) {
                    const playerNumber = this.gameState.board[y][x];
                    if (playerNumber > 0) {
                        const stoneColor = (playerNumber === 1) ? '#000' : '#FFF';
                        this.drawStone(x, y, stoneColor);
                    }
                }
            }
        }
    },

    drawStone(x, y, color) {
        this.ctx.beginPath();
        const stoneX = this.PADDING + x * this.CELL_SIZE;
        const stoneY = this.PADDING + y * this.CELL_SIZE;
        this.ctx.arc(stoneX, stoneY, this.CELL_SIZE / 2 - 2, 0, 2 * Math.PI);
        this.ctx.fillStyle = color;
        this.ctx.fill();
        this.ctx.strokeStyle = (color === '#000') ? '#FFF' : '#000';
        this.ctx.stroke();
    },

    // 이벤트 리스너 초기화 (캔버스 및 채팅)
    initEventListeners() {
        // 캔버스 클릭 리스너
        this.canvas.addEventListener('click', (event) => {
            if (!this.gameState.currentPlayerId || this.gameState.currentPlayerId !== this.loginedUser.id || this.gameState.isOver) {
                return;
            }

            const rect = this.canvas.getBoundingClientRect();
            const mouseX = event.clientX - rect.left;
            const mouseY = event.clientY - rect.top;

            const x = Math.round((mouseX - this.PADDING) / this.CELL_SIZE);
            const y = Math.round((mouseY - this.PADDING) / this.CELL_SIZE);

            if (x >= 0 && x < this.BOARD_SIZE && y >= 0 && y < this.BOARD_SIZE) {
                if (!this.gameState.board[y][x] || this.gameState.board[y][x] === 0) {
                    this.sendMessage('place_stone', { roomId: this.gameState.roomId, userId: this.loginedUser.id, x, y });
                }
            }
        });

        // 채팅 메시지 전송 이벤트 리스너
        this.sendChatBtn.addEventListener('click', () => {
            const message = this.chatInput.value.trim();
            if (message && this.gameState.roomId) {
                this.sendMessage('chat', { roomId: this.gameState.roomId, message: message });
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

    // 화면 초기화 헬퍼
    resetToSetupScreenWithMessage(message) {
        alert(message + "\n페이지를 새로고침합니다.");
        window.location.reload();
    }
};

document.addEventListener('DOMContentLoaded', () => OmokGame.init());
