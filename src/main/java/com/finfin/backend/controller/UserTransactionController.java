package com.finfin.backend.controller;

import com.finfin.backend.dto.app.transaction.BalanceDTOResponse;
import com.finfin.backend.dto.app.transaction.TransactionDTOResponse;
import com.finfin.backend.entity.enums.TransactionType;
import com.finfin.backend.service.TransactionService;
import com.finfin.backend.service.file.CsvExporter;
import com.finfin.backend.service.file.ExportData;
import com.finfin.backend.service.file.PdfExporter;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/transactions")
public class UserTransactionController {

    @Autowired
    TransactionService service;
    @Autowired
    ModelMapper mapper;

    @Autowired
    CsvExporter csvExporter;

    @Autowired
    PdfExporter pdfExporter;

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

    @GetMapping("/export")
    public ResponseEntity<byte[]> export(
            @RequestParam String format,
            @RequestParam(required = false) UUID walletId,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) TransactionType type,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {

        boolean pdf = "pdf".equalsIgnoreCase(format);
        if (!pdf && !"csv".equalsIgnoreCase(format)) {
            throw new IllegalArgumentException("Formato inválido");
        }
        ExportData data = service.exportData(walletId, categoryId, type, from, to);
        byte[] body = pdf ? pdfExporter.write(data) : csvExporter.write(data.rows());

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                        .filename("transacoes-" + LocalDate.now() + (pdf ? ".pdf" : ".csv")).build().toString())
                .contentType(pdf ? MediaType.APPLICATION_PDF : new MediaType("text", "csv", StandardCharsets.UTF_8))
                .body(body);
    }
}