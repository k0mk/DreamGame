package com.example.demo.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class Log {
    private int transaction_id;
    private long user_id;
    private String transaction_type;
    private int amount;
    private int balance_after_transaction;
    private String description;
    private String related_game;
    private String transaction_date;
}
