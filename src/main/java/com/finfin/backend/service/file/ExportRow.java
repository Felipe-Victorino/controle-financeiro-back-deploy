package com.finfin.backend.service.file;

import com.finfin.backend.entity.enums.TransactionType;

import java.math.BigDecimal;
import java.time.LocalDate;

public record ExportRow(LocalDate date, String wallet, String category, TransactionType type,
                        String description, BigDecimal value, String createdBy) {
}
