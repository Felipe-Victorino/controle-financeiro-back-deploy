package com.finfin.backend.controller;

import com.finfin.backend.dto.app.transaction.BalanceDTOResponse;
import com.finfin.backend.dto.app.transaction.TransactionDTOResponse;
import com.finfin.backend.service.TransactionService;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/transactions")
public class UserTransactionController {

    @Autowired
    TransactionService service;
    @Autowired
    ModelMapper mapper;

    @GetMapping("/recent")
    public ResponseEntity<List<TransactionDTOResponse>> recent(@RequestParam(defaultValue = "10") int limit) {
        return ResponseEntity.ok(service.listRecent(limit).stream()
                .map(t -> mapper.map(t, TransactionDTOResponse.class))
                .toList());
    }

    @GetMapping("/balance")
    public ResponseEntity<BalanceDTOResponse> balance() {
        return ResponseEntity.ok(service.totalBalance());
    }
}