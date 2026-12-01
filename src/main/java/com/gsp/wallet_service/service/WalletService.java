package com.gsp.wallet_service.service;

import com.gsp.wallet_service.dto.WalletTransactionResponse;
import com.gsp.wallet_service.entity.Wallet;
import com.gsp.wallet_service.entity.WalletTransaction;
import com.gsp.wallet_service.enums.TransactionStatus;
import com.gsp.wallet_service.enums.WalletTransactionType;
import com.gsp.wallet_service.exception.WalletNotFoundException;
import com.gsp.wallet_service.repository.WalletRepository;
import com.gsp.wallet_service.repository.WalletTransactionRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;


@Service
public class WalletService {

    private final WalletRepository walletRepository;
    private final WalletTransactionRepository walletTransactionRepository;

    public WalletService(WalletRepository walletRepository, WalletTransactionRepository walletTransactionRepository) {
        this.walletRepository = walletRepository;
        this.walletTransactionRepository = walletTransactionRepository;
    }

    @Transactional
    public Wallet createWallet(String ownerName) {
        Wallet wallet = new Wallet();
        wallet.setOwnerName(ownerName);
        return walletRepository.save(wallet);


    }

    @Transactional(readOnly = true)
    public Wallet getWallet(Long walletId) {
        return walletRepository.findById(walletId).orElseThrow(() ->
                new WalletNotFoundException("Wallet not found with id:" + walletId));
    }

    @Transactional
    public void deposit(Long walletId, BigDecimal amount) {
        Wallet wallet = walletRepository.findById(walletId)
                .orElseThrow(() -> new WalletNotFoundException("Wallet not found with id:" + walletId));
        wallet.credit(amount);
        WalletTransaction transaction = new WalletTransaction();
        transaction.setAmount(amount);
        transaction.setToWallet(wallet);
        transaction.setFromWallet(null);
        transaction.setStatus(TransactionStatus.SUCCESS);
        transaction.setType(WalletTransactionType.DEPOSIT);
        walletTransactionRepository.save(transaction);


    }

    @Transactional
    public void withdraw(Long walletId, BigDecimal amount) {
        Wallet wallet = walletRepository.findById(walletId)
                .orElseThrow(() -> new WalletNotFoundException("Wallet not found with id:" + walletId));
        wallet.debit(amount);

        WalletTransaction transaction = new WalletTransaction();
        transaction.setAmount(amount);
        transaction.setToWallet(null);
        transaction.setFromWallet(wallet);
        transaction.setStatus(TransactionStatus.SUCCESS);
        transaction.setType(WalletTransactionType.WITHDRAW);
        walletTransactionRepository.save(transaction);

    }


    @Transactional
    public void transfer(Long fromWalletId,
                         Long toWalletId,
                         BigDecimal amount) {

        if (fromWalletId.equals(toWalletId)) {
            throw new IllegalArgumentException(
                    "Source and destination wallets must be different"
            );
        }
        Long firstWalletId = Math.min(fromWalletId, toWalletId);
        Long secondWalletId = Math.max(fromWalletId, toWalletId);

        Wallet firstWallet = walletRepository.findByIdForUpdate(firstWalletId)
                .orElseThrow(() -> new WalletNotFoundException("Wallet not found with id:" + firstWalletId));

        Wallet secondWallet = walletRepository.findByIdForUpdate(secondWalletId)
                .orElseThrow(() -> new WalletNotFoundException("Wallet not found with id:" + secondWalletId));
        Wallet fromWallet = fromWalletId.equals(firstWalletId)
                ? firstWallet
                : secondWallet;

        Wallet toWallet = toWalletId.equals(firstWalletId)
                ? firstWallet
                : secondWallet;

        fromWallet.debit(amount);
        toWallet.credit(amount);
        WalletTransaction transaction = new WalletTransaction();
        transaction.setAmount(amount);
        transaction.setFromWallet(fromWallet);
        transaction.setToWallet(toWallet);
        transaction.setStatus(TransactionStatus.SUCCESS);
        transaction.setType(WalletTransactionType.TRANSFER);
        walletTransactionRepository.save(transaction);

    }

    public Page<WalletTransactionResponse> getTransactions(
            Long walletId,
            Pageable pageable
    ) {
        // 1. Check whether wallet exists
        walletRepository.findById(walletId)
                .orElseThrow(() ->
                        new WalletNotFoundException(
                                "Wallet not found with id: " + walletId
                        )
                );

        // 2. Enforce newest-first ordering
        Pageable sortedPageable = PageRequest.of(
                pageable.getPageNumber(),
                pageable.getPageSize(),
                Sort.by(
                        Sort.Order.desc("createdAt"),
                        Sort.Order.desc("id")
                )
        );

        // 3. Fetch sent and received transactions
        Page<WalletTransaction> transactions =
                walletTransactionRepository
                        .findByFromWallet_IdOrToWallet_Id(
                                walletId,
                                walletId,
                                sortedPageable
                        );

        // 4. Convert Entity to DTO
        return transactions.map(transaction ->
                new WalletTransactionResponse(
                        transaction.getId(),
                        transaction.getFromWallet() == null
                                ? null : transaction.getFromWallet().getId(),
                        transaction.getToWallet() == null
                                ? null : transaction.getToWallet().getId(),
                        transaction.getAmount(),
                        transaction.getType(),
                        transaction.getStatus(),
                        transaction.getCreatedAt()
                )
        );
    }
}
