<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ taglib uri="http://java.sun.com/jsp/jstl/core" prefix="c" %>
<c:set var="pageTitle" value="오목 게임"/>
<%@ include file="../common/header.jsp" %>
<link rel="stylesheet" href="/resource/css/rank-styles.css">
<style>
    #omok-container {
        display: flex;
        flex-direction: column;
        align-items: center;
        margin-top: 20px;
    }
    #game-and-chat {
        display: flex;
        gap: 20px;
        align-items: flex-start; /* 상단 정렬 */
    }
    #game-screen {
        display: flex;
        flex-direction: column;
        gap: 20px;
    }
    #board-container {
        border: 2px solid #333;
    }
    #game-info {
        display: flex;
        flex-direction: column;
        gap: 10px;
        min-width: 200px;
    }
    #status-box {
        font-size: 1.2em;
        font-weight: bold;
        color: #d9534f;
    }
    .player-info {
        border: 1px solid #ccc;
        padding: 10px;
        border-radius: 5px;
    }
    .player-info.current-turn {
        border-color: #337ab7;
        box-shadow: 0 0 5px rgba(51, 122, 183, 0.5);
    }
    #setup-screen {
        padding: 20px;
        border: 1px solid #ccc;
        border-radius: 8px;
    }

    /* 채팅 스타일 추가 */
    #chat-container {
        width: 300px;
        display: flex;
        flex-direction: column;
        height: 400px; /* 게임 캔버스 높이에 맞춤 */
    }
    #chat-messages {
        border: 1px solid #ccc;
        padding: 10px;
        height: calc(100% - 60px); /* input group 높이만큼 빼기 */
        overflow-y: auto;
        margin-bottom: 10px;
        display: flex;
        flex-direction: column;
        justify-content: flex-end; /* 아래부터 메시지 쌓이도록 */
    }
    .message { margin-bottom: 5px; }
    .message .author { font-weight: bold; }
    .message .text { margin-left: 5px; }
    .message.system { color: #888; font-style: italic; }
    .message.win { color: blue; font-weight: bold; }
    .message.lose { color: red; font-weight: bold; }
</style>

<div id="omok-container">
    <h2>오목 게임</h2>

    <div id="setup-screen">
        <p>보유 포인트: <strong id="current-points-display">${loginedUser.current_points}</strong></p>
        <div class="form-group">
            <label>베팅 금액:</label>
            <strong>${bet} P</strong>
            <input type="hidden" id="betting-point" value="${bet}">
        </div>
        <button id="create-room-btn" class="btn btn-primary">방 만들기</button>
        <button id="auto-match-btn" class="btn btn-success">자동 매칭</button>
        <button id="cancel-match-btn" class="btn btn-danger" style="display: none;">매칭 취소</button>
        <div id="matchmaking-status" style="margin-top: 10px; font-weight: bold;"></div>
	    <hr>
        <div class="form-group">
            <label for="room-id-input">참여 코드:</label>
            <input type="text" id="room-id-input" class="form-control" placeholder="코드를 입력하세요">
        </div>
        <button id="join-room-btn" class="btn btn-info">참여하기</button>
        <div id="room-id-display" style="margin-top: 15px;"></div>
    </div>

    <div id="game-and-chat" style="display: none;">
        <div id="game-screen">
            <div id="board-container">
                <canvas id="omok-board" width="400" height="400"></canvas>
            </div>
            <div id="game-info">
                <div id="status-box">상대방을 기다리는 중...</div>
                <div id="player1-info" class="player-info">
                    <strong>플레이어 1:</strong> <span id="player1-id"></span>
                </div>
                <div id="player2-info" class="player-info">
                    <strong>플레이어 2:</strong> <span id="player2-id"></span>
                </div>
                <div>
                    <strong>베팅 금액:</strong> <span id="game-bet-amount"></span>
                </div>
            </div>
        </div>
        <div id="chat-container">
            <h3>채팅</h3>
            <div id="chat-messages"></div>
            <div class="input-group">
                <input type="text" id="chat-input" class="form-control" placeholder="메시지를 입력하세요...">
                <span class="input-group-btn">
                    <button class="btn btn-default" type="button" id="send-chat-btn">전송</button>
                </span>
            </div>
        </div>
    </div>
</div>

<input type="hidden" id="loginedUserId" value="${loginedUser.id}" />
<input type="hidden" id="loginedUserNickname" value="${loginedUser.nickname}" />
<input type="hidden" id="gameName" value="${gameName}" />

<script src="/resource/js/basic.js"></script>
<script src="/resource/js/omok-game.js"></script>
<script src="/resource/js/omok-private.js"></script>
<script src="/resource/js/omok-matchmaking.js"></script>

<%@ include file="../common/footer.jsp" %>