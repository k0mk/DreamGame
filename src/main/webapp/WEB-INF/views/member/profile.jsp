<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="pageTitle" value="profile"/>
<%@include file="/WEB-INF/views/common/header.jsp" %>
<link rel="stylesheet" href="/resource/css/rank-styles.css"> <%-- 랭크 스타일 추가 --%>
<script src="/resource/js/scroll.js"></script>
<body>

    <div class="container mx-auto mt-8 p-4 bg-base-100 shadow-xl rounded-lg ">
        <div class="stats  w-full bg-base-200 shadow-md p-6l h-[510px]">
        
        	<div class="stat h-[480px]">
        		<div class="stat-title h-[24px]">User Profile</div>
                <div class="mb-4">
                    <strong class="block text-lg">Rank:</strong>
                    <span class="text-base-content text-lg rank-${rankInfo.name}"><c:out value="${rankInfo.name}" /></span>
                </div>
	            <div class="mb-4">
	                <strong class="block text-lg">User ID (Email):</strong>
	                <span class="text-base-content text-lg"><c:out value="${id}" /></span>
	            </div>
	            <div class="mb-4">
	                <strong class="block text-lg">Nickname:</strong>
	                <span class="text-base-content text-lg rank-${rankInfo.name}"><c:out value="${nick_name}" /></span>
	            </div>
	            <div class="mb-4">
	                <strong class="block text-lg">Points:</strong>
	                <span class="text-base-content text-lg"><c:out value="${point}" /></span>
	            </div>
                <a href="/member/settings" class="btn btn-primary mt-4">설정</a>
        	</div>
        	<div class="stat h-[480px]"> 
		        	<div class="stat-title h-[24px]">Transaction Log</div>
					    
                    <div id="log-scroll-area" class="flex overflow-y-scroll flex-wrap h-[420px]"> 
				    	<div class="overflow-x-auto w-full">
						  <table class="table table-zebra w-full">
						    <thead>
						      <tr>
						        <th class="w-[180px]">일시</th>
						        <th>거래유형</th>
						        <th>액수</th>
						        <th>잔액</th>
						        <th>설명</th>
						      </tr>
						    </thead>
						    <tbody id="log-tbody">
						    </tbody>
						  </table>
						</div>
				    </div>
                    
                    <div id="loading-spinner" style="display: none; text-align: center; padding: 10px;">
                        <span class="loading loading-spinner loading-sm"></span> 로그를 로딩 중...
                    </div>
				</div>
        </div>
    </div>
</body>
</html>
