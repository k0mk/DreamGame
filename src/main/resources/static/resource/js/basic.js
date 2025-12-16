function setupBettingLimit() {
    const bet = $('#betting-point');

	// 2. 숫자로 변환하여 사용
	const MIN_BETTING = parseInt(bet.attr('min')); // 10
    // 1. jQuery의 .on() 메서드로 'input' 이벤트를 걸어줍니다.
    bet.on('input', function() {
		let MAX_BETTING = parseInt(bet.attr('max'));
        // 2. $(this).val()로 현재 입력된 값을 가져옵니다.
        //    parseInt로 정수형으로 변환합니다.
        let value = parseInt($(this).val());

        // 입력 값이 유효한 숫자가 아닐 경우 처리 중단
        if (isNaN(value)) {
            return;
        }
	
        // 3. 최소 금액 제한
        if (value < MIN_BETTING) {
            // .val()로 값을 최소 금액으로 바로 조정합니다.
            $(this).val(MIN_BETTING);
            alert(`최소 베팅 금액은 ${MIN_BETTING}입니다.`);
            return; 
        } 
        
        // 4. 최대 금액 제한
        if (value > MAX_BETTING) {
            // .val()로 값을 최대 금액으로 바로 조정합니다.
            $(this).val(MAX_BETTING);
            alert(`최대 베팅 금액은 ${MAX_BETTING}입니다. 현재 포인트보다 높습니다.`);
        }
    });
}

