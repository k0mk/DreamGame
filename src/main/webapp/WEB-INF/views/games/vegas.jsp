<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="pageTitle" value="라스베가스"/>
<%@ include file="../common/header.jsp" %>
<link rel="stylesheet" href="/resource/css/rank-styles.css">
<style>
    /* ... (기존 스타일은 그대로 유지) ... */
    #vegas-container { display: flex; flex-direction: column; align-items: center; margin-top: 20px; }
    #game-and-chat { display: none; gap: 20px; align-items: flex-start; flex-wrap: wrap; justify-content: center; }
    #game-area { display: flex; flex-direction: column; gap: 20px; }
    #game-board { display: grid; grid-template-columns: repeat(3, 1fr); gap: 15px; padding: 15px; background-color: #006A4E; border: 5px solid #8B4513; border-radius: 10px; min-width: 600px; }
    .casino { background-color: #f5f5f5; border: 2px solid #333; border-radius: 8px; padding: 10px; text-align: center; min-height: 120px; display: flex; flex-direction: column; justify-content: space-between; cursor: pointer; }
    .casino:hover { background-color: #e9e9e9; }
    .casino h4 { margin-top: 0; margin-bottom: 10px; font-size: 24px; font-weight: bold; }
    .casino-money { font-weight: bold; color: green; margin-bottom: 5px; min-height: 30px; font-size: 1.1em; }
    .casino-dice-area { display: flex; flex-wrap: wrap; gap: 4px; justify-content: center; align-items: center; min-height: 40px; }
    .dice-icon { font-size: 24px; margin: 1px; } /* 주사위 아이콘 스타일 */
    #players-info-container { display: flex; justify-content: center; gap: 15px; width: 100%; flex-wrap: wrap; }
    .player-info { border: 1px solid #ccc; padding: 10px; border-radius: 5px; background-color: #f9f9f9; min-width: 180px; }
    .player-info.current-turn { border: 2px solid #007bff; box-shadow: 0 0 10px rgba(0,123,255,0.5); }
    .player-info h5 { margin: 0 0 5px; }
    .player-score { font-weight: bold; color: #007bff; }
    #my-dice-area { margin-top: 20px; padding: 15px; border: 1px solid #ddd; border-radius: 8px; text-align: center; }
    #current-dice-display { display: flex; justify-content: center; gap: 10px; margin: 10px 0; }
    .dice-option { border: 2px solid transparent; padding: 5px; border-radius: 4px; cursor: pointer; }
    .dice-option.selected { border-color: #007bff; background-color: #e0e0e0; }
    .dice-icon-small { font-size: 24px; }
    #setup-screen { padding: 20px; border: 1px solid #ccc; border-radius: 8px; max-width: 500px; margin: auto; }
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
    .message.my-message .author { color: #007bff; }
    .hidden-element {
        display: none !important;
    }
    .casino-clickable {
        border-color: #007bff !important; /* 클릭 가능할 때 파란색 테두리 */
        box-shadow: 0 0 15px rgba(0, 123, 255, 0.7) !important; /* 클릭 가능할 때 파란색 그림자 */
    }
</style>

<div id="vegas-container">
    <h2>라스베가스</h2>
    
    <!-- 게임 대기/시작 화면 -->
    <div id="setup-screen">
        <p>보유 포인트: <strong id="current-points-display">${loginedUser.current_points}</strong></p>
        
        <div class="form-group">
            <label>베팅 금액:</label>
            <strong>${bet} P</strong>
            <input type="hidden" id="betting-point" value="${bet}">
        </div>

        <div class="form-group">
            <label for="player-count">플레이어 수:</label>
            <select id="player-count" class="form-control">
                <option value="2">2명</option>
                <option value="3">3명</option>
                <option value="4">4명</option>
                <option value="5">5명</option>
            </select>
        </div>

        <div class="btn-group" role="group" aria-label="Game Modes">
            <button id="auto-match-btn" class="btn btn-success">자동 매칭</button>
            <button id="cancel-match-btn" class="btn btn-danger" style="display: none;">매칭 취소</button>
        </div>
        <div id="matchmaking-status" style="margin-top: 10px; font-weight: bold;"></div>
        
        <hr>

        <h4>비공개 방</h4>
        <div class="form-group">
            <input type="text" id="game-id-input" class="form-control" placeholder="참여 코드 입력">
        </div>
        <button id="create-vegas-room-btn" class="btn btn-primary">방 만들기</button>
        <button id="join-vegas-room-btn" class="btn btn-info">참여하기</button>
        <div id="vegas-room-id-display" class="mt-2"></div>
        
        <hr>
        <h4>대기 중인 플레이어</h4>
        <ul id="players-in-lobby">
            <!-- 플레이어 목록이 여기에 동적으로 추가됩니다 -->
        </ul>
        <button id="start-vegas-game-btn" class="btn btn-warning" style="display: none;">게임 시작</button>
        <br><br>
                <button type="button" class="btn btn-secondary" onclick="rulesModal.showModal()">게임 방법</button>
            </div>
        
            <!-- 게임 진행 화면 -->
            <div id="game-and-chat" style="display: none;">
                <div id="game-area">
                    <div id="game-info">
                        <h3>라운드 <span id="current-round">1</span> / 4</h3>
                        <div id="players-info-container">
                            <!-- 플레이어 정보가 여기에 동적으로 추가됩니다 -->
                        </div>
                    </div>
                    <div id="game-board">
                        <!-- 카지노가 여기에 동적으로 추가됩니다 -->
                    </div>
                    <div id="turn-status-message" class="text-center mt-4 hidden-element">
                        <h4>다른 플레이어의 차례입니다.</h4>
                    </div>
                    <div id="my-dice-area">
                        <h4>내 주사위</h4>
                        <p id="roll-status"></p>
                        <div id="dice-selection-area" class="flex justify-center gap-2 mt-4">
                            <button class="btn btn-lg dice-selection-btn" data-dice-value="1" disabled>1</button>
                            <button class="btn btn-lg dice-selection-btn" data-dice-value="2" disabled>2</button>
                            <button class="btn btn-lg dice-selection-btn" data-dice-value="3" disabled>3</button>
                            <button class="btn btn-lg dice-selection-btn" data-dice-value="4" disabled>4</button>
                            <button class="btn btn-lg dice-selection-btn" data-dice-value="5" disabled>5</button>
                            <button class="btn btn-lg dice-selection-btn" data-dice-value="6" disabled>6</button>
                        </div>
                        <div id="rolled-dice-display" class="flex justify-center gap-2 mt-2">
                             <!-- 굴린 주사위가 여기에 표시됩니다 (아이콘 등) -->
                        </div>
                        <button id="roll-dice-btn" class="btn btn-warning btn-lg" disabled>주사위 굴리기</button>
                    </div>
                </div>
        
                <div id="chat-container">
                    <h3>채팅</h3>
                    <div id="chat-messages" style="height: 550px;"></div>
                    <div class="input-group">
                        <input type="text" id="chat-input" class="form-control" placeholder="메시지를 입력하세요...">
                        <span class="input-group-btn">
                            <button class="btn btn-default" type="button" id="send-chat-btn">전송</button>
                        </span>
                    </div>
                </div>
            </div>
        </div>
        
        <!-- 게임 방법 Modal -->
        <dialog id="rulesModal" class="modal">
            <div class="modal-box w-11/12 max-w-5xl">
                <h3 class="font-bold text-lg" id="rulesModalLabel">라스베가스 게임 규칙</h3>
                <form method="dialog">
                    <button class="btn btn-sm btn-circle btn-ghost absolute right-2 top-2">✕</button>
                </form>
                <div class="modal-body py-4">
                    <h4>게임 목표</h4>
                    <p>4라운드에 걸쳐 가장 많은 돈을 버는 플레이어가 승리합니다.</p>
        
                    <h4>게임 준비</h4>
                    <ul>
                        <li>각 플레이어는 8개의 주사위를 가집니다.</li>
                        <li>라운드마다 6개의 카지노에 무작위로 상금이 배치됩니다. (최소 $50,000 이상)</li>
                    </ul>
        
                    <h4>게임 진행 (라운드)</h4>
                    <p>총 4라운드로 진행되며, 각 라운드는 다음과 같이 진행됩니다.</p>
                    <ol>
                        <li>
                            <strong>주사위 굴리기:</strong> 자신의 턴이 되면, 현재 보유한 모든 주사위를 굴립니다.
                        </li>
                        <li>
                            <strong>주사위 배치:</strong>
                            <ul>
                                <li>굴린 주사위 결과 중 <strong>하나의 숫자</strong>를 선택합니다. (예: 4가 3개 나왔다면 '4'를 선택)</li>
                                <li>선택한 숫자가 나온 주사위를 **모두** 해당 숫자의 카지노에 놓습니다. (예: '4' 주사위 3개를 '4번 카지노'에 놓습니다)</li>
                                <li>만약 선택한 주사위 숫자와 동일한 카지노에 다른 플레이어의 주사위가 있다면, 그 옆에 자신의 주사위를 추가합니다.</li>
                            </ul>
                        </li>
                        <li>
                            <strong>턴 종료:</strong> 주사위 배치가 끝나면 턴이 종료되고 다음 플레이어에게 차례가 넘어갑니다. 손에 남은 주사위는 다음 자신의 턴에 다시 굴립니다.
                        </li>
                    </ol>
                    <p>이 과정을 모든 플레이어가 자신의 주사위 8개를 전부 사용할 때까지 반복합니다.</p>
        
                    <h4>라운드 종료 및 정산</h4>
                    <p>모든 플레이어가 주사위를 다 사용하면 라운드가 종료되고 각 카지노별로 상금을 정산합니다.</p>
                    <ul>
                        <li><strong>1등 결정:</strong> 각 카지노에서 가장 많은 주사위를 놓은 플레이어가 1등이 됩니다.</li>
                        <li><strong>동점(타이) 규칙:</strong> 만약 한 카지노에 가장 많은 주사위를 놓은 플레이어가 여러 명이라면(예: A플레이어 3개, B플레이어 3개, C플레이어 1개), 동점인 플레이어(A와 B)의 주사위는 **모두 무효** 처리됩니다. 그 후 남은 플레이어들(C) 중에서 순위를 다시 정합니다.</li>
                        <li><strong>상금 분배:</strong> 각 카지노에 걸린 상금 카드 중 가장 액수가 큰 카드를 1등이 가져갑니다. 만약 상금 카드가 여러 장 있다면, 2등이 두 번째로 큰 카드를, 3등이 세 번째 카드를 가져갑니다.</li>
                    </ul>
                    
                    <h4>게임 종료</h4>
                    <p>4라운드가 끝나면 게임이 종료되고, 각자 획득한 돈을 모두 합산하여 가장 많은 돈을 가진 플레이어가 최종 승리합니다.</p>
                </div>
                <div class="modal-action">
                    <form method="dialog">
                        <button class="btn">닫기</button>
                    </form>
                </div>
            </div>
        </dialog>
<input type="hidden" id="loginedUserId" value="${loginedUser.id}" />
<input type="hidden" id="loginedUserNumericId" value="${loginedUser.user_id}" />
<input type="hidden" id="loginedUserNickname" value="${loginedUser.nickname}" />
<input type="hidden" id="gameName" value="${gameName}" />

<script src="/resource/js/basic.js"></script>
<script src="/resource/js/vegas-game.js?v=20241216"></script>
<script src="/resource/js/vegas-private.js"></script>
<script src="/resource/js/vegas-matchmaking.js"></script>

<%@ include file="../common/footer.jsp" %>