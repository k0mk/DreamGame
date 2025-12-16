<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="pageTitle" value="설정"/>
<%@include file="/WEB-INF/views/common/header.jsp" %>
<link rel="stylesheet" href="/resource/css/rank-styles.css"> <%-- 랭크 스타일 추가 --%>

<body>
    <div class="container mx-auto mt-8 p-4 bg-base-100 shadow-xl rounded-lg">
        <h1 class="text-2xl font-bold mb-4">설정</h1>

        <div class="mb-6">
            <h2 class="text-xl font-semibold mb-2">닉네임 변경</h2>
            <div class="form-control">
                <label class="label">
                    <span class="label-text">새 닉네임</span>
                </label>
                <input type="text" id="new_nickname" placeholder="새 닉네임을 입력해주세요" class="input input-bordered" value="${nickName}">
                <button id="change_nickname_btn" class="btn btn-primary mt-2">변경</button>
            </div>
        </div>

        <div>
            <h2 class="text-xl font-semibold mb-2">회원 탈퇴</h2>
            <p class="text-warning mb-2">이 작업은 되돌릴 수 없습니다. 모든 데이터가 손실됩니다.</p>
            <button id="delete_account_btn" class="btn btn-error">회원 탈퇴</button>
        </div>
    </div>

    <script>
        document.getElementById('change_nickname_btn').addEventListener('click', function() {
            const new_nickname = document.getElementById('new_nickname').value;
            fetch('/member/change-nickname', {
                method: 'POST',
                headers: {
                    'Content-Type': 'application/x-www-form-urlencoded',
                },
                body: 'new_nickname=' + encodeURIComponent(new_nickname)
            })
            .then(response => response.json())
            .then(data => {
                if (data.rsCode.startsWith('S-')) {
                    alert('닉네임이 성공적으로 변경되었습니다!');
                    window.location.reload();
                } else {
                    alert('닉네임 변경 중 오류 발생: ' + data.rsMsg);
                }
            });
        });

        document.getElementById('delete_account_btn').addEventListener('click', function() {
            if (confirm('정말로 회원 탈퇴하시겠습니까?')) {
                fetch('/member/delete-account', {
                    method: 'POST',
                })
                .then(response => response.json())
                .then(data => {
                    if (data.rsCode.startsWith('S-')) {
                        alert('회원 탈퇴가 성공적으로 처리되었습니다.');
                        window.location.href = '/';
                    } else {
                        alert('회원 탈퇴 중 오류 발생: ' + data.rsMsg);
                    }
                });
            }
        });
    </script>
</body>
</html>