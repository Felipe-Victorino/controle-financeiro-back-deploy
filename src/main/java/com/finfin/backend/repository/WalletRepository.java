package com.finfin.backend.repository;

import com.finfin.backend.entity.User;
import com.finfin.backend.entity.Wallet;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface WalletRepository extends JpaRepository<Wallet, UUID> {

    List<Wallet> findAllByOwner(User owner);

    // WalletRepository
    @Query("select distinct w from wallet w left join w.members m " +
            "where w.owner.id = :userId or m.user.id = :userId")
    List<Wallet> findAllAccessibleBy(@Param("userId") Long userId);


}
