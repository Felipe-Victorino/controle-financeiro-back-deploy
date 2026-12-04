package com.finfin.backend.controller;

import com.finfin.backend.dto.app.GeminiDTOResponse;
import com.finfin.backend.dto.app.category.CategoryDTOResponse;
import com.finfin.backend.dto.app.transaction.TransactionSummaryDTOResponse;
import com.finfin.backend.entity.Transaction;
import com.finfin.backend.security.UserAuthProvider;
import com.finfin.backend.service.GeminiService;
import com.finfin.backend.service.TransactionService;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;


@RestController
@RequestMapping("/ai")
public class GeminiController {

    @Autowired
    GeminiService service;

    @Autowired
    TransactionService transactionService;

    @Autowired
    ModelMapper mapper;

    @GetMapping("summary")
    public ResponseEntity<GeminiDTOResponse> getSummary() {
        List<Transaction> transactions = transactionService.listRecent(40);
        List<TransactionSummaryDTOResponse> summary = transactions.stream()
                .map(transaction -> mapper.map(transaction, TransactionSummaryDTOResponse.class))
                .toList();

        String result = service.getTransactionSummary(summary);


        return ResponseEntity.ok(new GeminiDTOResponse(result));
    }
}
