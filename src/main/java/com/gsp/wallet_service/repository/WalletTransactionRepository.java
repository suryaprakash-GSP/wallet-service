package com.gsp.wallet_service.repository;

import com.gsp.wallet_service.entity.WalletTransaction;
import org.springframework.data.domain.Page;
import org.springframework.data.jpa.repository.JpaRepository;

import org.springframework.data.domain.Pageable;

public interface WalletTransactionRepository extends JpaRepository<WalletTransaction, Long> {
    Page<WalletTransaction> findByFromWallet_IdOrToWallet_Id(
            Long fromWalletId,
            Long toWalletId,
            Pageable pageable
    );
}
