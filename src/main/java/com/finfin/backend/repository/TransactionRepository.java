package com.finfin.backend.repository;

import com.finfin.backend.entity.Transaction;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TransactionRepository extends JpaRepository<Transaction, Long> {
    List<Transaction> findByWalletIdOrderByDateTransactionDescIdDesc(UUID walletId);

    Optional<Transaction> findByIdAndWalletId(Long id, UUID walletId);

    @Query("select t from transaction t " +
            "where t.createdBy.id = :userId " +
            "and exists (select m.id from wallet_member m where m.wallet = t.wallet and m.user.id = :userId) " +
            "order by t.dateTransaction desc, t.id desc")
    List<Transaction> findRecentForUser(@Param("userId") Long userId, Pageable pageable);

    @Query("select t.type as txType, sum(t.value) as total from transaction t " +
            "where t.wallet.id = :walletId group by t.type")
    List<TransactionTotal> sumByTypeForWallet(@Param("walletId") UUID walletId);

    @Query("select t.type as txType, sum(t.value) as total from transaction t " +
            "where t.wallet.id in (select m.wallet.id from wallet_member m where m.user.id = :userId) " +
            "group by t.type")
    List<TransactionTotal> sumByTypeForUser(@Param("userId") Long userId);

    @Query("select t from transaction t join fetch t.wallet join fetch t.category join fetch t.createdBy " +
            "where t.wallet.id = :walletId and t.dateTransaction between :from and :to " +
            "order by t.dateTransaction desc, t.id desc")
    List<Transaction> findForExportByWallet(@Param("walletId") UUID walletId,
                                            @Param("from") LocalDate from, @Param("to") LocalDate to);

    @Query("select t from transaction t join fetch t.wallet join fetch t.category join fetch t.createdBy " +
            "where t.category.id = :categoryId and t.dateTransaction between :from and :to " +
            "and t.wallet.id in (select m.wallet.id from wallet_member m where m.user.id = :userId) " +
            "order by t.dateTransaction desc, t.id desc")
    List<Transaction> findForExportByCategory(@Param("categoryId") Long categoryId, @Param("userId") Long userId,
                                              @Param("from") LocalDate from, @Param("to") LocalDate to);
}
