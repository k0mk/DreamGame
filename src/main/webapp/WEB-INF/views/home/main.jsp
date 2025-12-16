<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="pageTitle" value="Main"/>
<%@include file="/WEB-INF/views/common/header.jsp" %>

    <div class="container mx-auto mt-8 p-4">
        <h2 class="text-3xl font-bold mb-4">Welcome to the Dream World!</h2>

                <p class="text-lg">Player, <span class="font-semibold text-primary"><c:out value="${nick_name}" /></span>!</p>
                <p class="text-lg">Your points: <span class="font-semibold text-secondary"><c:out value="${current_points}" /></span></p>
                <div class="mt-6">
                    <a href="/member/profile" class="btn btn-primary">View Profile</a>
                </div>
    </div>
<%@ include file="../common/footer.jsp" %>