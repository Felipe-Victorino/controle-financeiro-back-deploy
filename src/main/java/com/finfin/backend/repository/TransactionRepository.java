package com.finfin.backend.repository;

import com.finfin.backend.entity.Transaction;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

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
}
