package com.example.demo.dao;

import org.apache.ibatis.annotations.Delete; // 🚩 DELETE 쿼리를 위한 어노테이션
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param; // 🚩 파라미터 이름을 SQL에 매핑하기 위한 어노테이션

@Mapper // MyBatis Mapper 임을 명시
public interface TransactionRepository {

    @Delete("DELETE FROM TRANSACTION_LOG " +
            "WHERE transaction_date < DATE_SUB(NOW(), INTERVAL #{days} DAY)")
    public int deleteLogsOlderThanDays(@Param("days") int days); // @Param을 사용하여 SQL의 #{days}와 연결

}