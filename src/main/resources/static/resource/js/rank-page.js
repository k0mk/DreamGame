document.addEventListener('DOMContentLoaded', () => {
    // --- DOM Elements ---
    const rankingTypeSelect = document.getElementById('ranking-type-select');
    const gradeFilterSelect = document.getElementById('grade-filter-select');
    const gameFilterButtons = document.getElementById('game-filter-buttons');
    const rankingTbody = document.getElementById('ranking-tbody');
    const loadingSpinner = document.getElementById('loading-spinner');
    const rankingTableHead = document.getElementById('ranking-table-head');
    const rankingScrollArea = document.getElementById('ranking-scroll-area');

    // --- State Variables ---
    let currentRankingType = rankingTypeSelect.value; // 'win_rate' or 'points'
    let currentGradeFilter = gradeFilterSelect.value; // 'Bronze', 'Silver', etc. or '' for all
    let currentGameName = ''; // Used for 'win_rate' ranking
    let offset = 0;
    const limit = 20;
    let isLoading = false;
    let isLastPage = false;
    let initialLoad = true; // To handle initial default selection for game buttons

    // --- Event Listeners ---
    rankingTypeSelect.addEventListener('change', () => {
        currentRankingType = rankingTypeSelect.value;
        resetRankingState();
        updateFilterUIVisibility();
        updateTableHeader(); // 헤더 업데이트 호출 추가
        loadRanking();
    });

    gradeFilterSelect.addEventListener('change', () => {
        currentGradeFilter = gradeFilterSelect.value;
        resetRankingState();
        loadRanking();
    });

    gameFilterButtons.addEventListener('click', (event) => {
        const target = event.target;
        if (target.classList.contains('game-btn')) {
            // Remove 'btn-primary' from all game buttons
            gameFilterButtons.querySelectorAll('.game-btn').forEach(btn => {
                btn.classList.remove('btn-primary');
            });
            // Add 'btn-primary' to the clicked button
            target.classList.add('btn-primary');
            currentGameName = target.dataset.gameName;
            resetRankingState();
            loadRanking();
        }
    });

    rankingScrollArea.addEventListener('scroll', () => {
        if (rankingScrollArea.scrollTop + rankingScrollArea.clientHeight >= rankingScrollArea.scrollHeight - 100 && !isLoading && !isLastPage) {
            loadRanking();
        }
    });

    // --- Functions ---
    function resetRankingState() {
        rankingTbody.innerHTML = '';
        offset = 0;
        isLastPage = false;
        isLoading = false;
    }

    function updateFilterUIVisibility() {
        // 등급 필터는 항상 활성화
        gradeFilterSelect.disabled = false; 

        if (currentRankingType === 'points') {
            gameFilterButtons.style.display = 'none'; // 포인트 랭킹일 때는 게임 필터 버튼 숨김
        } else { // 'win_rate'
            gameFilterButtons.style.display = 'flex'; // 승률 랭킹일 때는 게임 필터 버튼 표시
            // Select the first game button if no game is selected, or if changing from points
            if (!currentGameName && gameFilterButtons.children.length > 0) {
                const firstGameBtn = gameFilterButtons.querySelector('.game-btn');
                firstGameBtn.classList.add('btn-primary');
                currentGameName = firstGameBtn.dataset.gameName;
            }
        }
    }

    function loadRanking() {
        if (isLoading || isLastPage) return;

        isLoading = true;
        loadingSpinner.style.display = 'block';

        let apiUrl = '';
        let params = { limit: limit, offset: offset };

        // 등급 필터는 항상 적용될 수 있음
        if (currentGradeFilter) {
            params.grade = currentGradeFilter;
        }

        if (currentRankingType === 'points') {
            apiUrl = '/api/ranking/points';
        } else { // 'win_rate'
            if (!currentGameName) {
                // If game name is not selected, select the first one by default
                const firstGameBtn = gameFilterButtons.querySelector('.game-btn');
                if (firstGameBtn) {
                    currentGameName = firstGameBtn.dataset.gameName;
                    firstGameBtn.classList.add('btn-primary');
                } else {
                    // No games available, handle appropriately
                    rankingTbody.innerHTML = '<tr><td colspan="5" class="text-center text-gray-500">게임 랭킹이 없습니다.</td></tr>';
                    isLoading = false;
                    loadingSpinner.style.display = 'none';
                    return;
                }
            }
            apiUrl = `/api/ranking/${currentGameName}`;
        }

        fetch(apiUrl + '?' + new URLSearchParams(params))
            .then(response => response.json())
            .then(data => {
                if (data.rsCode === 'S-1') {
                    const rankings = data.rsData;
                    if (rankings.length === 0) {
                        isLastPage = true;
                        if (offset === 0) {
                            rankingTbody.innerHTML = '<tr><td colspan="5" class="text-center text-gray-500">랭킹 정보가 없습니다.</td></tr>';
                        }
                    } else {
                        appendRankingsToTable(rankings);
                        offset += rankings.length;
                        if (rankings.length < limit) {
                            isLastPage = true;
                        }
                    }
                } else {
                    alert('랭킹 불러오기 실패: ' + data.rsMsg);
                    isLastPage = true; // Prevent further loading on error
                }
            })
            .catch(error => {
                console.error('Error loading ranking:', error);
                alert('랭킹 로드 중 오류가 발생했습니다.');
                if (offset === 0) {
                    rankingTbody.innerHTML = '<tr><td colspan="5" class="text-center text-red-500">랭킹 로드 중 오류 발생</td></tr>';
                }
            })
            .finally(() => {
                isLoading = false;
                loadingSpinner.style.display = 'none';
            });
    }

    function appendRankingsToTable(rankings) {
        let html = '';
        const currentRank = offset; // Start rank from current offset

        rankings.forEach((entry, index) => {
            const rankNumber = currentRank + index + 1;
            const rankName = (entry.rank_info && entry.rank_info.name) ? entry.rank_info.name : 'Unranked';
            const rankClass = `rank-${rankName}`;
            const winRate = entry.win_rate !== undefined ? `${entry.win_rate.toFixed(2)}%` : 'N/A';

            if (currentRankingType === 'points') {
                html += `
                    <tr>
                        <td>${rankNumber}</td>
                        <td><span class="${rankClass}">${entry.nickname}</span></td>
                        <td>${entry.current_points}</td>
                        <td><span class="${rankClass}">${rankName}</span></td>
                    </tr>
                `;
            } else { // 'win_rate'
                html += `
                    <tr>
                        <td>${rankNumber}</td>
                        <td><span class="${rankClass}">${entry.nickname}</span></td>
                        <td>${entry.win_count}</td>
                        <td>${entry.lose_count}</td>
                        <td>${winRate}</td>
                    </tr>
                `;
            }
        });
        rankingTbody.insertAdjacentHTML('beforeend', html);
    }

    function updateTableHeader() {
        let headHtml = '<tr>';
        if (currentRankingType === 'points') {
            headHtml += '<th>순위</th><th>닉네임</th><th>포인트</th><th>등급</th>';
        } else { // 'win_rate'
            headHtml += '<th>순위</th><th>닉네임</th><th>승</th><th>패</th><th>승률</th>';
        }
        headHtml += '</tr>';
        rankingTableHead.innerHTML = headHtml;
    }

    // --- Initial Load ---
    updateFilterUIVisibility(); // Set initial visibility for filters
    updateTableHeader();
    loadRanking();
});