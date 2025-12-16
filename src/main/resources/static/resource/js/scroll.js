$(document).ready(function() {
    const scrollArea = $('#log-scroll-area');
    const logTbody = $('#log-tbody');
    const spinner = $('#loading-spinner');
    
    let offset = 0;
    const limit = 20; // 한 번에 가져올 로그 개수 (100개는 너무 많을 수 있어 20개로 조정)
    let isLoading = false;
    let isLastPage = false; 
	
	console.log("--- 디버깅 시작 ---");

    // ----------------------------------------------------
    // 초기 로드: 첫 20개 로그를 가져옵니다.
    // ----------------------------------------------------
    loadLogs();

    // ----------------------------------------------------
    // 스크롤 이벤트 감지
    // ----------------------------------------------------
    scrollArea.on('scroll', function() {
        // 스크롤 영역의 높이
        const scrollHeight = scrollArea.prop('scrollHeight');
        // 현재 스크롤 위치
        const scrollTop = scrollArea.scrollTop();
        // 보이는 영역의 높이
        const clientHeight = scrollArea.prop('clientHeight');

        // 바닥에서 10픽셀 이내에 도달했고, 로딩 중이 아니며, 마지막 페이지가 아닐 때
        if (scrollTop + clientHeight >= scrollHeight - 10 && !isLoading && !isLastPage) {
            loadLogs();
        }
    });


    // ----------------------------------------------------
    // 로그 데이터 로드 및 APPEND 함수
    // ----------------------------------------------------
    function loadLogs() {
        if (isLastPage) return;

        isLoading = true;
        spinner.show();
        
        // 🚩 AJAX 요청: 서버의 로그 API 호출
		    $.ajax({
		        url: '/api/transactions/logs',
		        type: 'POST', // 서버가 POST로 설정되어 있으므로 POST 유지
		        data: {
		            limit: limit,
		            offset: offset
		        },
		        success: function(data) {
		            console.log("서버 응답 데이터:", data);
		            
		            // 🚩 1. 서버 응답 코드 (rsCode) 확인
		            if (data.rsCode !== "S-1") {
		                // S-1이 아니면 실패로 간주하고 알림 후 중단
		                alert('로그 불러오기 실패: ' + data.rsMsg);
		                isLoading = false;
		                spinner.hide();
		                return;
		            }
		            
		            // 🚩 2. 실제 로그 데이터는 rsData 필드에 있음
		            const logs = data.rsData; 
		            
		            if (!logs || logs.length === 0) { // 로그 배열이 없거나 비어있는 경우
		                isLastPage = true;
		                if (offset === 0) {
		                     // 초기 로드부터 데이터가 없을 경우
		                     logTbody.append('<tr><td colspan="5" class="text-center text-gray-500">거래 기록이 없습니다.</td></tr>');
		                }
		            } else {
		                // 로그 데이터를 테이블에 추가
		                appendLogsToTable(logs);
		                
		                // 다음 요청을 위한 offset 업데이트
		                offset += logs.length;
		                
		                // 만약 가져온 데이터가 limit보다 적으면 마지막 페이지로 간주
		                if (logs.length < limit) {
		                    isLastPage = true;
		                }
		            }
		        },
		        error: function(xhr, status, error) {
		            console.error("로그 로드 실패:", error);
		            // HTTP 오류 메시지 표시
		            logTbody.append('<tr><td colspan="5" class="text-error text-center">로그 로딩 중 오류가 발생했습니다. (HTTP Error)</td></tr>');
		        },
		        complete: function() {
		            isLoading = false;
		            spinner.hide();
		        }
		    });
		}

    // 로그 데이터를 HTML 테이블 행으로 변환하여 추가하는 함수
    function appendLogsToTable(logs) {
        let html = '';
        logs.forEach(log => {
            html += `
                <tr>
                    <td>${log.transaction_date}</td>
                    <td>${log.transaction_type}</td>
                    <td>${log.amount}</td>
                    <td>${log.balance_after_transaction}</td>
                    <td>${log.description}</td>
                </tr>
            `;
        });
        logTbody.append(html);
    }
});
