package com.finfin.backend.repository;

import com.finfin.backend.entity.enums.TransactionType;

import java.math.BigDecimal;

// repository/TransactionTotal.java
public interface TransactionTotal {
    TransactionType getTxType();

    BigDecimal getTotal();
}
