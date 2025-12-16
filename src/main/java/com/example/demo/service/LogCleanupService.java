// LogCleanupService.java
package com.example.demo.service;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional; // 데이터 일관성을 위해 추가

import com.example.demo.dao.TransactionRepository;

import lombok.RequiredArgsConstructor;

@Service
public class LogCleanupService {

    private final TransactionRepository transactionRepository;

    public LogCleanupService(TransactionRepository transactionRepository) {
        this.transactionRepository = transactionRepository;
    }

    /** 
     * @Scheduled(cron = "초 분 시 일 월 요일")
     * 매일 새벽 3시 0분 0초에 실행되도록 설정합니다.
     */
    @Scheduled(cron = "0 0 3 * * *") 
    @Transactional // 삭제 작업은 트랜잭션으로 묶어 안정성을 높입니다.
    public void cleanupOldLogs() {
        System.out.println("⏳ [로그 클린업] 3일 지난 거래 로그 삭제 작업 시작...");

        try {
            // 3일이 지난 로그를 삭제하는 Repository 메서드 호출
            int deletedCount = transactionRepository.deleteLogsOlderThanDays(3); 
            
            System.out.println("✅ [로그 클린업] 총 " + deletedCount + "건의 로그가 삭제되었습니다.");
            
        } catch (Exception e) {
            System.err.println("❌ [로그 클린업] 로그 삭제 중 오류 발생: " + e.getMessage());
            // 필요시 로깅 시스템에 오류 기록
        }
    }
}