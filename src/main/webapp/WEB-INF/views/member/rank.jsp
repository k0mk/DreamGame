<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="pageTitle" value="Ranking"/>
<%@include file="/WEB-INF/views/common/header.jsp" %>
<link rel="stylesheet" href="/resource/css/rank-styles.css"> <%-- 등급별 스타일시트 추가 --%>
<script src="/resource/js/rank-page.js" defer></script> <%-- 새 랭킹 페이지 스크립트 --%>

<body>
    <div class="container mx-auto p-4 bg-base-100 shadow-xl rounded-lg">
        <h1 class="text-2xl font-bold mb-4">Game Ranking</h1>

        <div class="flex flex-wrap gap-2 mb-4">
            <%-- 랭킹 타입 선택 --%>
            <select id="ranking-type-select" class="select select-bordered w-full max-w-xs">
                <option value="win_rate">승률 랭킹</option>
                <option value="points">포인트 랭킹</option>
            </select>
            
            <%-- 등급 필터 선택 (포인트 랭킹에만 해당) --%>
            <select id="grade-filter-select" class="select select-bordered w-full max-w-xs">
                <option value="">전체 등급</option>
                <option value="Bronze">브론즈</option>
                <option value="Silver">실버</option>
                <option value="Gold">골드</option>
                <option value="Platinum">플래티넘</option>
                <option value="Diamond">다이아몬드</option>
            </select>

            <%-- 게임 선택 버튼 (승률 랭킹에만 해당) --%>
            <div id="game-filter-buttons" class="flex flex-wrap gap-2">
                <c:forEach items="${gameNames}" var="gameName">
                    <button class="btn btn-outline game-btn" data-game-name="${gameName}">${gameName}</button>
                </c:forEach>
            </div>
        </div>

        <%-- 랭킹 테이블 --%>
        <div id="ranking-scroll-area" class="flex overflow-y-scroll flex-wrap h-[450px] border rounded">
            <div class="overflow-x-auto w-full">
                <table class="table table-zebra w-full">
                    <thead id="ranking-table-head">
                        <%-- 헤더는 JavaScript에서 동적으로 로드 --%>
                    </thead>
                    <tbody id="ranking-tbody">
                        <%-- Ranking data will be loaded here by JavaScript --%>
                    </tbody>
                </table>
            </div>
        </div>
        
        <%-- 로딩 스피너 --%>
        <div id="loading-spinner" style="display: none; text-align: center; padding: 10px;">
            <span class="loading loading-spinner loading-sm"></span> 랭킹을 로딩 중...
        </div>
    </div>
<%@ include file="../common/footer.jsp" %>
