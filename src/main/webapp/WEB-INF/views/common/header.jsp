<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ taglib uri="http://java.sun.com/jsp/jstl/core" prefix="c" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<!DOCTYPE html>
<html>
<head>
<link href="https://cdn.jsdelivr.net/npm/daisyui@latest/dist/full.css" rel="stylesheet" type="text/css" />
<script src="https://cdn.tailwindcss.com"></script>
<script src="https://code.jquery.com/jquery-3.5.1.min.js"></script>
<title>${pageTitle }</title>
</head>
<body>
<input type="hidden" id="current_user_points" value="${sessionScope.loginedUser.current_points}" />
<div class="header navbar bg-base-100 shadow-md">
    <div class="navbar-start">
        <a class="btn btn-ghost text-xl normal-case" href="/">My App</a>
    </div>
    <div class="navbar-end">
	    <div class="drawer drawer-end text-right z-50">
	        <input id="my-drawer-5" type="checkbox" class="drawer-toggle" />
	        <div class="drawer-content">
	          <!-- Page content here -->
	          <label for="my-drawer-5" class="drawer-button btn btn-primary">
		          <svg xmlns="http://www.w3.org/2000/svg" class="h-5 w-5" fill="none" viewBox="0 0 24 24" stroke="currentColor">
		          <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M4 6h16M4 12h8m-8 6h16" />
		          </svg>
	          </label>
	        </div>
	        <div class="drawer-side">
	          <label for="my-drawer-5" aria-label="close sidebar" class="drawer-overlay"></label>
	          <ul class="menu bg-base-200 min-h-full w-80 p-4">
	                        <li><a href="/member/profile">Profile</a></li>
	                        <li><a href="/member/rank">Rank</a></li>
	                        <li><a href="/member/logout">Logout</a></li>
	                        <li><a href="/games/rpsGame">가위바위보</a></li>
	                        <li><a href="/games/remind">생각의 방</a></li>
	                        <li><button onclick="updateBetButtons('omok_bet_modal'); omok_bet_modal.showModal()">오목</button></li>
	                        <li><button onclick="updateBetButtons('vegas_bet_modal'); vegas_bet_modal.showModal()">라스베가스</button></li>
	            </ul>
	        </div>
      	</div>
    </div>
</div>

<!-- 출석체크 모달 -->
<dialog id="attendance_modal" class="modal">
  <div class="modal-box">
    <h3 class="font-bold text-lg">출석체크</h3>
    <p class="py-4">오늘의 출석 포인트를 수령하시겠습니까? <strong>1,000 포인트</strong>가 지급됩니다.</p>
    <div class="modal-action">
      <button class="btn btn-primary" id="claim_attendance_btn">수령</button>
      <button class="btn" onclick="document.getElementById('attendance_modal').close()">닫기</button>
    </div>
  </div>
</dialog>

<!-- Omok Bet Modal -->
<dialog id="omok_bet_modal" class="modal">
  <div class="modal-box">
    <h3 class="font-bold text-lg">오목 베팅 금액 선택</h3>
    <div class="py-4">
      <c:set var="betString" value="100|500|1000|5000|10000|50000|100000|500000" />
      <c:set var="bets" value="${fn:split(betString, '|')}" />
      <c:forEach var="bet" items="${bets}">
        <a href="/games/omok?bet=${bet}" class="btn btn-primary m-1 game-bet-link omok-bet-link" data-bet="${bet}" data-original-href="/games/omok?bet=${bet}">${bet} P</a>
      </c:forEach>
    </div>
    <div class="modal-action">
      <form method="dialog">
        <button class="btn">닫기</button>
      </form>
    </div>
  </div>
</dialog>

<!-- Vegas Bet Modal -->
<dialog id="vegas_bet_modal" class="modal">
  <div class="modal-box">
    <h3 class="font-bold text-lg">라스베가스 베팅 금액 선택</h3>
    <div class="py-4">
      <c:set var="betString" value="100|500|1000|5000|10000|50000|100000|500000" />
      <c:set var="bets" value="${fn:split(betString, '|')}" />
      <c:forEach var="bet" items="${bets}">
        <a href="/games/vegas?bet=${bet}" class="btn btn-primary m-1 game-bet-link vegas-bet-link" data-bet="${bet}" data-original-href="/games/vegas?bet=${bet}">${bet} P</a>
      </c:forEach>
    </div>
    <div class="modal-action">
      <form method="dialog">
        <button class="btn">닫기</button>
      </form>
    </div>
  </div>
</dialog>

<script>
    function updateBetButtons(modalId) {
        const currentUserPoints = parseInt(document.getElementById('current_user_points').value);
        const modalElement = document.getElementById(modalId);
        const gameBetLinks = modalElement.querySelectorAll('.game-bet-link');

        gameBetLinks.forEach(link => {
            const betAmount = parseInt(link.dataset.bet);
            if (currentUserPoints < betAmount) {
                link.classList.add('btn-disabled');
                link.style.cursor = 'not-allowed';
                link.style.pointerEvents = 'none'; // Prevent click events
                link.removeAttribute('href'); // Remove href
            } else {
                link.classList.remove('btn-disabled');
                link.style.cursor = 'pointer';
                link.style.pointerEvents = 'auto'; // Restore click events
                // Restore the original href attribute
                link.setAttribute('href', link.dataset.originalHref);
            }
        });
    }

    // 페이지 로드 시 출석체크 모달 표시 여부 확인
    $(document).ready(function() {
        const showModal = "${showAttendanceModal}" === "true";
        if (showModal) {
            document.getElementById('attendance_modal').showModal();
        }
    });

    // "수령" 버튼 클릭 이벤트
    $('#claim_attendance_btn').on('click', function() {
        $.ajax({
            type: 'POST',
            url: '/member/attendance',
            success: function(response) {
                if (response.rsCode.startsWith('S-')) {
                    alert(response.rsMsg); // "출석체크가 완료되어 1000포인트를 받으셨습니다."
                    location.reload(); // 페이지를 새로고침하여 포인트 업데이트
                } else {
                    alert('오류: ' + response.rsMsg);
                }
                document.getElementById('attendance_modal').close();
            },
            error: function(xhr, status, error) {
                const response = xhr.responseJSON;
                if (response && response.rsMsg) {
                    alert('오류: ' + response.rsMsg);
                } else {
                    alert('출석 포인트를 지급하는 중 오류가 발생했습니다.');
                }
                document.getElementById('attendance_modal').close();
            }
        });
    });
</script>
</body>
</html>
</body>
</html>