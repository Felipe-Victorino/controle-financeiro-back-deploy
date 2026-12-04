package com.finfin.backend.service;

import com.finfin.backend.dto.app.transaction.BalanceDTOResponse;
import com.finfin.backend.entity.Category;
import com.finfin.backend.entity.Transaction;
import com.finfin.backend.entity.User;
import com.finfin.backend.entity.Wallet;
import com.finfin.backend.entity.enums.TransactionType;
import com.finfin.backend.event.TransactionChangedEvent;
import com.finfin.backend.exception.ResourceNotFoundException;
import com.finfin.backend.repository.CategoryRepository;
import com.finfin.backend.repository.TransactionRepository;
import com.finfin.backend.repository.TransactionTotal;
import com.finfin.backend.security.UserAuthProvider;
import com.finfin.backend.service.file.ExportData;
import com.finfin.backend.service.file.ExportRow;
import lombok.NonNull;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
public class TransactionService {

    @Autowired
    TransactionRepository repository;

    @Autowired
    TransactionEventService eventService;
    @Autowired
    CategoryRepository categoryRepository;
    @Autowired
    WalletService walletService;
    @Autowired
    UserAuthProvider authProvider;

    @Autowired
    ApplicationEventPublisher publisher;

    public List<Transaction> list(UUID walletId) {
        walletService.findAccessible(walletId);
        return repository.findByWalletIdOrderByDateTransactionDescIdDesc(walletId);
    }

    private Transaction findInWallet(UUID walletId, Long id) {
        return repository.findByIdAndWalletId(id, walletId)
                .orElseThrow(() -> new ResourceNotFoundException("Transação não encontrada"));
    }

    private Category resolveCategory(Long categoryId, TransactionType type, User user) {
        Category category = categoryRepository.findByIdAndOwnerId(categoryId, user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Categoria não encontrada"));
        if (category.getType() != type) {
            throw new IllegalArgumentException("O tipo da transação deve ser igual ao tipo da categoria");
        }
        return category;
    }

    public Transaction get(UUID walletId, Long id) {
        walletService.findAccessible(walletId);
        return findInWallet(walletId, id);
    }

    public Transaction insert(UUID walletId, Long categoryId, @NonNull Transaction t) {
        Wallet wallet = walletService.findWritable(walletId);
        User current = authProvider.getAuthenticatedUser();

        t.setWallet(wallet);
        t.setCreatedBy(current);
        t.setCategory(resolveCategory(categoryId, t.getType(), current));
        Transaction trans = repository.save(t);
        publisher.publishEvent(new TransactionChangedEvent(walletId, "inserted"));
        return trans;
    }

    public Transaction update(UUID walletId, Long id, Long categoryId, @NonNull Transaction changes) {
        walletService.findWritable(walletId);
        Transaction tdb = findInWallet(walletId, id);

        tdb.setType(changes.getType());
        tdb.setValue(changes.getValue());
        tdb.setDescription(changes.getDescription());
        tdb.setDateTransaction(changes.getDateTransaction());
        tdb.setCategory(resolveCategory(categoryId, changes.getType(),
                authProvider.getAuthenticatedUser()));
        Transaction trans = repository.save(tdb);
        publisher.publishEvent(new TransactionChangedEvent(walletId, "inserted"));
        return trans;
    }

    public void delete(UUID walletId, Long id) {
        walletService.findWritable(walletId);
        repository.delete(findInWallet(walletId, id));
        publisher.publishEvent(new TransactionChangedEvent(walletId, "inserted"));
    }

    public SseEmitter openStream(UUID walletId) {
        walletService.findAccessible(walletId);
        return eventService.register(walletId);
    }

    public List<Transaction> listRecent(int limit) {
        Long userId = authProvider.getAuthenticatedUser().getId();
        int size = Math.clamp(limit, 1, 50);   // clamp what the client asks for
        return repository.findRecentForUser(userId, PageRequest.of(0, size));
    }

    public BalanceDTOResponse walletBalance(UUID walletId) {
        walletService.findAccessible(walletId);   // 404 for non-members
        return toBalance(repository.sumByTypeForWallet(walletId));
    }

    public BalanceDTOResponse totalBalance() {
        Long userId = authProvider.getAuthenticatedUser().getId();
        return toBalance(repository.sumByTypeForUser(userId));
    }

    private BalanceDTOResponse toBalance(List<TransactionTotal> totals) {
        BigDecimal receipts = BigDecimal.ZERO;
        BigDecimal expenses = BigDecimal.ZERO;
        for (TransactionTotal t : totals) {
            if (t.getTxType() == TransactionType.RECEIPT) receipts = t.getTotal();
            else expenses = t.getTotal();
        }
        return new BalanceDTOResponse(receipts, expenses, receipts.subtract(expenses));
    }

    private static final int MAX_EXPORT_ROWS = 5000;

    @Transactional(readOnly = true)
    public ExportData exportData(UUID walletId, Long categoryId, TransactionType type,
                                 LocalDate from, LocalDate to) {
        if (walletId == null && categoryId == null) {
            throw new IllegalArgumentException("Informe uma carteira ou uma categoria");
        }
        User user = authProvider.getAuthenticatedUser();
        LocalDate start = from != null ? from : LocalDate.of(1900, 1, 1);
        LocalDate end = to != null ? to : LocalDate.of(9999, 12, 31);

        List<String> scope = new ArrayList<>();
        List<Transaction> found;
        if (walletId != null) {
            Wallet wallet = walletService.findAccessible(walletId);
            scope.add("Carteira: " + wallet.getName());
            found = repository.findForExportByWallet(walletId, start, end);
            if (categoryId != null) {   // both filters: narrow the wallet's rows
                found = found.stream().filter(t -> t.getCategory().getId().equals(categoryId)).toList();
                found.stream().findFirst().ifPresent(t -> scope.add("Categoria: " + t.getCategory().getName()));
            }
        } else {
            Category category = categoryRepository.findByIdAndOwnerId(categoryId, user.getId())
                    .orElseThrow(() -> new ResourceNotFoundException("Categoria não encontrada"));
            scope.add("Categoria: " + category.getName());
            found = repository.findForExportByCategory(categoryId, user.getId(), start, end);
        }

        List<ExportRow> rows = found.stream()
                .filter(t -> type == null || t.getType() == type)
                .map(t -> new ExportRow(t.getDateTransaction(), t.getWallet().getName(), t.getCategory().getName(),
                        t.getType(), t.getDescription(), t.getValue(), t.getCreatedBy().getName()))
                .toList();

        if (rows.size() > MAX_EXPORT_ROWS) {
            throw new IllegalArgumentException("Muitos registros; reduza o período");
        }
        return new ExportData(String.join(" | ", scope), rows);
    }
}